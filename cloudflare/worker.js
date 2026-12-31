/**
 * Imagic — Cloudflare Workers AI Proxy (10,000 Neurons/day FREE tier)
 *
 * Cara deploy (2 menit):
 * 1. Buka https://dash.cloudflare.com -> Workers & Pages -> Create -> Worker
 * 2. Paste isi file ini ke editor worker.js -> Deploy
 * 3. Settings -> Bindings -> Add binding -> Workers AI -> variable name: AI
 * 4. (Disarankan) Settings -> Variables and Secrets -> Add Secret: API_KEY
 * 5. Masukkan URL https://nama-worker.akun.workers.dev & API_KEY di tab Pengaturan Imagic
 */
export default {
  async fetch(request, env) {
    if (request.method !== "POST") {
      return new Response("Method Not Allowed", { status: 405 });
    }

    if (env.API_KEY) {
      const auth = request.headers.get("Authorization") || "";
      if (auth !== `Bearer ${env.API_KEY}`) {
        return new Response(JSON.stringify({ error: "Unauthorized" }), {
          status: 401,
          headers: { "Content-Type": "application/json" },
        });
      }
    }

    try {
      const body = await request.json();
      const prompt = (body.prompt || "").toString().slice(0, 500);
      if (!prompt) {
        return new Response(JSON.stringify({ error: "Prompt wajib diisi" }), {
          status: 400,
          headers: { "Content-Type": "application/json" },
        });
      }

      const result = await env.AI.run("@cf/black-forest-labs/flux-1-schnell", {
        prompt,
        num_steps: 4,
      });

      return new Response(JSON.stringify({ image: result.image }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    } catch (err) {
      return new Response(JSON.stringify({ error: "Gagal memproses gambar" }), {
        status: 500,
        headers: { "Content-Type": "application/json" },
      });
    }
  },
};
