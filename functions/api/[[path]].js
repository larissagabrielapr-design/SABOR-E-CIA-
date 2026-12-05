export async function onRequest({ request, env }) {
  if (!env.SABOR_API_ORIGIN) return new Response('Serviço indisponível', { status: 503 });
  const origem = new URL(env.SABOR_API_ORIGIN);
  if (origem.protocol !== 'https:') return new Response('Serviço indisponível', { status: 503 });
  const entrada = new URL(request.url);
  const destino = new URL(origem.origin);
  destino.pathname = entrada.pathname;
  destino.search = entrada.search;

  const headers = new Headers();
  for (const nome of ['accept', 'content-type', 'authorization']) {
    const valor = request.headers.get(nome);
    if (valor) headers.set(nome, valor);
  }
  const response = await fetch(destino, {
    method: request.method,
    headers,
    body: request.method === 'GET' || request.method === 'HEAD' ? undefined : request.body,
    redirect: 'manual',
  });
  return new Response(response.body, {
    status: response.status,
    headers: {
      'Content-Type': response.headers.get('Content-Type') || 'application/json',
      'Cache-Control': 'no-store',
    },
  });
}
