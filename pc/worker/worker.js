/**
 * DrKhaste Relay — Cloudflare Worker (Durable Object WebSocket relay)
 *
 * Bridges the Android "DrKhaste PC Control" app (HTTP POST JSON) with the
 * laptop agent `pc/agent.py` (persistent WebSocket connection).
 *
 * Routes:
 *   GET  /health  -> {"ok":true,"service":"drkhaste-relay"}
 *   POST /relay   -> authenticated RPC to the laptop agent
 *   WS   /relay   -> laptop agent attaches here (Authorization: Bearer TOKEN)
 *   "/" is kept as an alias for /relay
 *
 * Secret: TOKEN (required, at least 32 characters).
 */

const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "Content-Type, Authorization",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
};

function json(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8", ...CORS },
  });
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS });
    }
    if (url.pathname === "/health") {
      return json({ ok: true, service: "drkhaste-relay" });
    }

    const token = env.TOKEN;
    if (!token || token.length < 32) {
      return json({ error: "Worker TOKEN secret must be at least 32 characters" }, 500);
    }
    const auth = request.headers.get("Authorization") || "";
    if (auth !== `Bearer ${token}`) {
      return json({ error: "unauthorized" }, 401);
    }
    const stub = env.RELAY.get(env.RELAY.idFromName("main"));
    return stub.fetch(request);
  },
};

export class Relay {
  constructor() {
    this.pending = new Map();
    this.agent = null;
  }

  async fetch(request) {
    const upgrade = request.headers.get("Upgrade");
    if (upgrade && upgrade.toLowerCase() === "websocket") {
      const pair = new WebSocketPair();
      const [client, server] = Object.values(pair);
      server.accept();
      if (this.agent) {
        try {
          this.agent.close(1000, "replaced");
        } catch (_) {}
      }
      this.agent = server;
      server.addEventListener("message", (event) => {
        let data;
        try {
          data = JSON.parse(event.data);
        } catch (_) {
          return;
        }
        const done = this.pending.get(data.id);
        if (done) {
          this.pending.delete(data.id);
          done(JSON.stringify(data));
        }
      });
      const detach = () => {
        if (this.agent === server) this.agent = null;
        for (const [, done] of this.pending) {
          done(JSON.stringify({ ok: false, error: "اتصال لپ‌تاپ قطع شد." }));
        }
        this.pending.clear();
      };
      server.addEventListener("close", detach);
      server.addEventListener("error", detach);
      return new Response(null, { status: 101, webSocket: client });
    }

    if (request.method !== "POST") {
      return json({ error: "POST required" }, 405);
    }
    if (!this.agent) {
      return json({ ok: false, out: "لپ‌تاپ وصل نیست." });
    }
    let payload;
    try {
      payload = await request.json();
    } catch (_) {
      return json({ error: "invalid JSON body" }, 400);
    }
    const id = crypto.randomUUID();
    const answer = new Promise((resolve) => {
      this.pending.set(id, resolve);
      setTimeout(() => {
        if (this.pending.delete(id)) {
          resolve(JSON.stringify({ ok: false, error: "پاسخی از لپ‌تاپ نرسید." }));
        }
      }, 115000);
    });
    try {
      this.agent.send(JSON.stringify({ ...payload, id }));
    } catch (_) {
      this.agent = null;
      this.pending.delete(id);
      return json({ ok: false, out: "لپ‌تاپ وصل نیست." });
    }
    const data = await answer;
    return new Response(data, {
      headers: { "Content-Type": "application/json; charset=utf-8", ...CORS },
    });
  }
}
