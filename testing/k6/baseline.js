import http from "k6/http";import {check,sleep} from "k6";import {Trend,Rate} from "k6/metrics";
const latency=new Trend("health_latency",true),errors=new Rate("health_errors"),target=__ENV.TARGET_URL;
if(!target||!/^https:\/\//i.test(target))throw Error("TARGET_URL must be approved HTTPS staging health endpoint");
export const options={scenarios:{baseline:{executor:"constant-vus",vus:100,duration:"1m"}},thresholds:{http_req_failed:["rate<0.02"],http_req_duration:["p(95)<1500"],health_errors:["rate<0.02"]}};
export default function(){const r=http.get(target,{timeout:"10s"});latency.add(r.timings.duration);errors.add(r.status<200||r.status>=400);check(r,{"health responds":x=>x.status>=200&&x.status<400});sleep(.2);}
