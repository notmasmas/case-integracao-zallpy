import { expect, type Page, type Request } from "@playwright/test";

// Nothing listens on this origin: every API call must be simulated by the test.
export const e2eApiUrl = "http://127.0.0.1:5198";

type Method = "GET" | "POST" | "PUT" | "PATCH" | "DELETE";

type MockResponse = {
  status?: number;
  body?: unknown;
};

/**
 * Simulates the backend for one test. Register every expected call with
 * `on()` before navigating; any other call to the API origin is answered with
 * 501 and fails the test in `expectNoUnexpectedCalls()`.
 */
export async function mockApi(page: Page) {
  const handlers = new Map<string, MockResponse>();
  const calls: Request[] = [];
  const unexpected: string[] = [];

  await page.route(`${e2eApiUrl}/**`, async (route) => {
    const request = route.request();
    if (request.method() === "OPTIONS") {
      await route.fulfill({ status: 204, headers: corsHeaders });
      return;
    }

    const key = `${request.method()} ${new URL(request.url()).pathname}`;
    calls.push(request);
    const handler = handlers.get(key);
    if (!handler) {
      unexpected.push(key);
      await route.fulfill({ status: 501, headers: corsHeaders });
      return;
    }

    await route.fulfill({
      status: handler.status ?? 200,
      headers: corsHeaders,
      contentType: "application/json",
      body: handler.body === undefined ? "" : JSON.stringify(handler.body),
    });
  });

  return {
    on(method: Method, path: string, response: MockResponse = {}) {
      handlers.set(`${method} ${path}`, response);
    },
    callsTo(method: Method, path: string) {
      return calls.filter(
        (request) =>
          request.method() === method && new URL(request.url()).pathname === path,
      );
    },
    expectNoUnexpectedCalls() {
      expect(unexpected, "chamadas à API sem simulação").toEqual([]);
    },
  };
}

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "*",
  "Access-Control-Allow-Methods": "GET, POST, PUT, PATCH, DELETE, OPTIONS",
};
