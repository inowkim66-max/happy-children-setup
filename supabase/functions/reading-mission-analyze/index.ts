// Happy Children (HC) Server-Side Gemini Reading Speech Analysis & Reward Gate Edge Function (Deno / Supabase)
// Security rules:
// 1. Reads GEMINI_API_KEY exclusively from server environment (Deno.env.get("GEMINI_API_KEY")).
// 2. Verifies caller JWT + family membership / device access via Supabase Auth & RLS tables.
// 3. Uses Gemini ONLY for reading transcription & passage comparison (NEVER as biometric speaker authentication).
// 4. Grants reward ONLY when server speaker verification == 'VERIFIED' AND reading passed AND non-duplicate AND within daily cap.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

function jsonResponse(body: Record<string, unknown>, status: number): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" }
  });
}

function uint8ToBase64(bytes: Uint8Array): string {
  let binary = "";
  const chunkSize = 0x8000;
  for (let i = 0; i < bytes.length; i += chunkSize) {
    const chunk = bytes.subarray(i, i + chunkSize);
    binary += String.fromCharCode(...chunk);
  }
  return btoa(binary);
}

interface GeminiReadingComparison {
  transcript: string;
  similarityScore: number;
  omittedSegments: string[];
  repeatedSegments: string[];
  uncertainNotes: string;
  passed: boolean;
  feedbackKo: string;
}

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return jsonResponse({ error: "Method not allowed" }, 405);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  const publicKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
  const geminiApiKey = Deno.env.get("GEMINI_API_KEY") ?? "";
  if (!supabaseUrl || !serviceKey || !publicKey) {
    return jsonResponse({ error: "Supabase server configuration missing" }, 500);
  }
  const authHeader = req.headers.get("Authorization") ?? "";
  const tokenMatch = authHeader.match(/^Bearer\s+(.+)$/i);
  const jwt = tokenMatch?.[1]?.trim() ?? "";
  if (!jwt) {
    return jsonResponse({ error: "Missing Bearer authorization token" }, 401);
  }

  const adminClient = createClient(supabaseUrl, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false }
  });

  const { data: userData, error: userErr } = await adminClient.auth.getUser(jwt);
  const caller = userData?.user;
  if (userErr || !caller) {
    return jsonResponse({ error: "Invalid or expired session token" }, 401);
  }

  let body: Record<string, unknown>;
  try {
    const input = await req.json();
    if (!input || typeof input !== "object" || Array.isArray(input)) {
      return jsonResponse({ error: "Invalid reading submission" }, 400);
    }
    body = input;
  } catch {
    return jsonResponse({ error: "Invalid JSON payload" }, 400);
  }

  const { submissionId, deviceId, missionId, speakerAttemptId, audioStoragePath } = body;
  if (typeof submissionId !== "string" || !/^[a-zA-Z0-9_-]{1,100}$/.test(submissionId) ||
      typeof deviceId !== "string" || !deviceId ||
      typeof missionId !== "string" || !missionId ||
      typeof speakerAttemptId !== "string" || !speakerAttemptId ||
      typeof audioStoragePath !== "string") {
    return jsonResponse({ error: "Missing or invalid reading submission fields" }, 400);
  }

  const userClient = createClient(supabaseUrl, publicKey, {
    global: { headers: { Authorization: `Bearer ${jwt}` } },
    auth: { persistSession: false, autoRefreshToken: false }
  });
  const { data: device, error: deviceError } = await userClient
    .from("child_devices").select("family_id, child_name").eq("id", deviceId).maybeSingle();
  if (deviceError || !device) {
    return jsonResponse({ error: "Device access denied" }, 403);
  }
  const { data: mission, error: missionError } = await userClient
    .from("reading_missions").select("passage_text, pass_threshold_percent, child_name")
    .eq("mission_id", missionId).eq("device_id", deviceId)
    .eq("family_id", device.family_id).eq("is_active", true).maybeSingle();
  if (missionError || !mission || mission.child_name !== device.child_name) {
    return jsonResponse({ error: "Active reading mission unavailable" }, 404);
  }
  const { data: attempt, error: attemptError } = await adminClient
    .from("speaker_verification_attempts")
    .select("audio_sha256, child_voice_profiles!inner(consent_granted)")
    .eq("attempt_id", speakerAttemptId).eq("status", "VERIFIED")
    .eq("mission_id", missionId).eq("family_id", device.family_id).eq("device_id", deviceId)
    .eq("child_name", mission.child_name)
    .eq("child_voice_profiles.family_id", device.family_id)
    .eq("child_voice_profiles.device_id", deviceId)
    .eq("child_voice_profiles.child_name", mission.child_name)
    .eq("child_voice_profiles.consent_granted", true)
    .eq("child_voice_profiles.enrollment_status", "ENROLLED")
    .is("child_voice_profiles.consent_revoked_at", null)
    .is("child_voice_profiles.deleted_at", null)
    .maybeSingle();
  if (attemptError || !attempt) {
    return jsonResponse({ error: "Current speaker verification and consent required" }, 403);
  }

  const path = `${device.family_id}/${deviceId}/reading_${submissionId}`;
  if (audioStoragePath !== `${path}.wav` && audioStoragePath !== `${path}.m4a`) {
    return jsonResponse({ error: "Invalid reading audio path" }, 400);
  }
  async function storedResult(): Promise<Response | null> {
    const { data: saved, error } = await adminClient.from("reading_submissions")
      .select("speaker_attempt_id, audio_storage_path, speaker_verified, passed, reward_granted, reward_minutes_granted, recognized_transcript, similarity_percent, omitted_words, repeated_words, uncertain_notes, feedback_ko")
      .eq("submission_id", submissionId).eq("family_id", device.family_id)
      .eq("device_id", deviceId).eq("mission_id", missionId).maybeSingle();
    if (error) return jsonResponse({ error: "Could not load reading analysis" }, 500);
    if (!saved) return null;
    if (saved.speaker_attempt_id !== speakerAttemptId ||
        saved.audio_storage_path !== audioStoragePath || !saved.speaker_verified) {
      return jsonResponse({ error: "Reading submission already recorded" }, 409);
    }

    let reward: unknown = { granted: false, earnedMinutes: 0, reason: "READING_NOT_PASSED" };
    if (saved.reward_granted) {
      reward = { granted: true, alreadyClaimed: true, earnedMinutes: saved.reward_minutes_granted };
    } else if (saved.passed) {
      const { data, error: rewardError } = await adminClient.rpc("claim_reading_mission_reward", {
        target_submission_id: submissionId
      });
      if (rewardError) return jsonResponse({ error: "Reading analysis saved but reward could not be checked" }, 503);
      reward = data;
    }

    return jsonResponse({
      submissionId,
      speakerVerified: true,
      analysis: {
        transcript: saved.recognized_transcript,
        similarityScore: saved.similarity_percent,
        omittedSegments: saved.omitted_words,
        repeatedSegments: saved.repeated_words,
        uncertainNotes: saved.uncertain_notes,
        passed: saved.passed,
        feedbackKo: saved.feedback_ko
      },
      reward
    }, 200);
  }

  const previous = await storedResult();
  if (previous) return previous;

  if (!geminiApiKey.trim()) {
    return jsonResponse(
      {
        errorCode: "GEMINI_API_KEY_NOT_CONFIGURED",
        error: "Supabase Edge Function 시크릿에 GEMINI_API_KEY가 설정되지 않았습니다."
      },
      503
    );
  }

  const { data: audio, error: downloadError } = await adminClient.storage
    .from("hc-reading-audio").download(audioStoragePath);
  if (downloadError || !audio || !audio.size || audio.size > 10 * 1024 * 1024) {
    return jsonResponse({ error: "Reading audio is missing or exceeds the size limit" }, 400);
  }
  const audioBytes = await audio.arrayBuffer();
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", audioBytes));
  const audioSha256 = Array.from(digest, byte => byte.toString(16).padStart(2, "0")).join("");
  if (audioSha256 !== attempt.audio_sha256.toLowerCase()) {
    return jsonResponse({ error: "Audio does not match the verified recording" }, 403);
  }
  const audioBase64 = uint8ToBase64(new Uint8Array(audioBytes));
  const mimeType = audioStoragePath.endsWith(".wav") ? "audio/wav" : "audio/mp4";
  const targetPassage = mission.passage_text;
  const passThresholdPercent = mission.pass_threshold_percent;

  // Call Gemini API server-side for Korean speech transcription & passage comparison ONLY
  const systemPrompt = [
    "당신은 한국어 초등학생 독서 미션 평가 도우미입니다.",
    "주의: 화자(어린이 본인 여부) 판정은 절대 수행하지 마세요.",
    "어린이의 발음 미숙, 말하기 속도 차이, 약간의 주변 소음으로 인한 STT 오인식 가능성을 배려해 관대하면서도 공정하게 평가하세요.",
    "잡음이나 발화 불명으로 확신할 수 없는 단어/구간은 틀렸다고 단정하지 말고 uncertainNotes에 정직하게 표기하세요.",
    "반드시 다음 JSON 스키마만 출력하세요:",
    "{",
    '  "transcript": "인식된 한국어 전체 문장",',
    '  "similarityScore": 0~100 정수,',
    '  "omittedSegments": ["누락된 핵심 구절"],',
    '  "repeatedSegments": ["반복해서 읽은 구절"],',
    '  "uncertainNotes": "소음/발음으로 정확히 판정하기 어려운 구간 설명 (없으면 빈 문자열)",',
    '  "passed": true 또는 false,',
    '  "feedbackKo": "어린이에게 따뜻한 한국어 격려 및 피드백"',
    "}"
  ].join("\n");

  const userPrompt = [
    `원문 글:\n${targetPassage}`,
    `통과 기준 일치율: ${passThresholdPercent}%`,
    "첨부된 어린이 독서 녹음 오디오를 듣고 한국어 텍스트로 전사한 뒤 원문과 비교해 JSON으로 답하세요."
  ].join("\n\n");

  const geminiUrl = `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(geminiApiKey)}`;
  let parsedResult: GeminiReadingComparison;
  try {
    const geminiResp = await fetch(geminiUrl, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        contents: [
          {
            role: "user",
            parts: [
              { text: `${systemPrompt}\n\n${userPrompt}` },
              {
                inlineData: {
                  mimeType,
                  data: audioBase64
                }
              }
            ]
          }
        ],
        generationConfig: {
          temperature: 0.2,
          responseMimeType: "application/json"
        }
      })
    });

    if (!geminiResp.ok) {
      return jsonResponse(
        {
          errorCode: "GEMINI_UPSTREAM_ERROR",
          error: `Gemini 서버 분석 실패 (HTTP ${geminiResp.status})`
        },
        502
      );
    }

    const geminiJson = await geminiResp.json();
    const rawText: string =
      geminiJson?.candidates?.[0]?.content?.parts?.[0]?.text ?? "";
    const jsonClean = rawText.replace(/^```json\s*/i, "").replace(/```$/i, "").trim();
    const rawParsed = JSON.parse(jsonClean);
    if (typeof rawParsed.similarityScore !== "number" || !Number.isFinite(rawParsed.similarityScore)) {
      throw new Error("Invalid analysis score");
    }
    const similarity = Math.max(0, Math.min(100, Math.round(rawParsed.similarityScore)));
    const passed = similarity >= passThresholdPercent;
    parsedResult = {
      transcript: typeof rawParsed.transcript === "string" ? rawParsed.transcript : "",
      similarityScore: similarity,
      omittedSegments: Array.isArray(rawParsed.omittedSegments) ? rawParsed.omittedSegments.map(String) : [],
      repeatedSegments: Array.isArray(rawParsed.repeatedSegments) ? rawParsed.repeatedSegments.map(String) : [],
      uncertainNotes: typeof rawParsed.uncertainNotes === "string" ? rawParsed.uncertainNotes : "",
      passed,
      feedbackKo: typeof rawParsed.feedbackKo === "string" ? rawParsed.feedbackKo : ""
    };
  } catch {
    return jsonResponse(
      {
        errorCode: "GEMINI_PARSE_ERROR",
        error: "Gemini 응답 분석 실패"
      },
      502
    );
  }

  const { error: saveError } = await adminClient.from("reading_submissions").insert({
    submission_id: submissionId,
    mission_id: missionId,
    family_id: device.family_id,
    device_id: deviceId,
    child_name: mission.child_name,
    speaker_attempt_id: speakerAttemptId,
    speaker_verified: true,
    audio_bucket: "hc-reading-audio",
    audio_storage_path: audioStoragePath,
    recognized_transcript: parsedResult.transcript,
    similarity_percent: parsedResult.similarityScore,
    omitted_words: parsedResult.omittedSegments,
    repeated_words: parsedResult.repeatedSegments,
    uncertain_notes: parsedResult.uncertainNotes,
    passed: parsedResult.passed,
    analysis_status: parsedResult.passed ? "PASSED" : "FAILED",
    feedback_ko: parsedResult.feedbackKo
  });
  if (saveError && saveError.code !== "23505") {
    return jsonResponse({ error: "Could not save reading analysis" }, 500);
  }
  const result = await storedResult();
  if (result) return result;
  return jsonResponse({ error: "Reading verification already used" }, 409);
});
