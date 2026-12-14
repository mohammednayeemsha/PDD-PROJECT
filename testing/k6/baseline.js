import http from "k6/http";
import { check, sleep } from "k6";
import { Trend, Rate } from "k6/metrics";

const latency = new Trend("health_latency", true);
const errors = new Rate("health_errors");
const target = __ENV.TARGET_URL;
const vus = Number(__ENV.LOAD_VUS || "100");
const duration = __ENV.LOAD_DURATION || "1m";

if (!target || !/^https:\/\//i.test(target)) {
  throw new Error("TARGET_URL must be an approved HTTPS endpoint.");
}
if (!Number.isInteger(vus) || vus < 1) {
  throw new Error("LOAD_VUS must be a positive integer.");
}

export const options = {
  scenarios: {
    baseline: {
      executor: "constant-vus",
      vus,
      duration,
    },
  },
  thresholds: {
    http_req_failed: ["rate<0.02"],
    http_req_duration: ["p(95)<1500"],
    health_errors: ["rate<0.02"],
  },
};

export default function () {
  const response = http.get(target, { timeout: "10s" });
  latency.add(response.timings.duration);
  errors.add(response.status < 200 || response.status >= 400);
  check(response, { "health endpoint responds": (r) => r.status >= 200 && r.status < 400 });
  sleep(0.2);
}
