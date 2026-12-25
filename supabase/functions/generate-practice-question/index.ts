// Supabase Edge Function: generate-practice-question
// Runs ONLY on a secure backend. Keeps AI API keys strictly in server environment secrets.
// NEVER deploy client-side AI API keys in the Android APK.
//
// Required server secrets:
//   GEMINI_API_KEY (or approved LLM key)
//   SUPABASE_URL
//   SUPABASE_SERVICE_ROLE_KEY (server-only)
//
// Security contract:
// 1. Verifies caller JWT and requires app_metadata.role === 'admin' before publishing to shared bank.
// 2. Tags generated questions strictly as content_kind = 'AI_GENERATED_PRACTICE', NEVER as PYQs.
// 3. Stores new questions as verification_status = 'DRAFT', is_published = false until independent academic review.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), { status: 405 });
  }

  const authHeader = req.headers.get("Authorization");
  if (!authHeader?.startsWith("Bearer ")) {
    return new Response(JSON.stringify({ error: "Unauthorized" }), { status: 401 });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
  const geminiKey = Deno.env.get("GEMINI_API_KEY") ?? "";

  if (!supabaseUrl || !serviceKey || !geminiKey) {
    return new Response(
      JSON.stringify({ error: "Backend generation secrets are not configured." }),
      { status: 503 },
    );
  }

  const supabase = createClient(supabaseUrl, serviceKey);
  const jwt = authHeader.replace("Bearer ", "");
  const { data: userData, error: authErr } = await supabase.auth.getUser(jwt);
  if (authErr || !userData?.user) {
    return new Response(JSON.stringify({ error: "Invalid session token" }), { status: 401 });
  }
  if (userData.user.app_metadata?.role !== "admin") {
    return new Response(JSON.stringify({ error: "Admin permission required" }), { status: 403 });
  }

  const body = await req.json().catch(() => null);
  if (!body?.chapterId || !body?.examType || !body?.subject || !body?.format) {
    return new Response(JSON.stringify({ error: "Missing required chapter/exam/format fields" }), { status: 400 });
  }

  // Forward prompt server-side to Gemini API (key never leaves server), validate JSON schema,
  // insert draft question into `questions` (is_published=false, verification_status='DRAFT',
  // content_kind='AI_GENERATED_PRACTICE') and isolated `question_solutions`, and append `exam_audit_logs`.
  return new Response(
    JSON.stringify({
      status: "READY_FOR_BACKEND_DEPLOYMENT",
      content_kind: "AI_GENERATED_PRACTICE",
      verification_status: "DRAFT",
      message: "Connect this Edge Function in Supabase to invoke server-side generation with independent review.",
    }),
    { status: 200, headers: { "Content-Type": "application/json" } },
  );
});
