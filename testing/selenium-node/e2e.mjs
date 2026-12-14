import {Builder,By,until} from "selenium-webdriver";
import chrome from "selenium-webdriver/chrome.js";
import fs from "node:fs";
import {fileURLToPath} from "node:url";
const base=process.env.BASE_URL;
if(!base||!/^https:\/\//i.test(base)||/localhost|127\.0\.0\.1/i.test(base))throw Error("BASE_URL must be the live HTTPS GitHub Pages URL.");
const outDir=fileURLToPath(new URL("../../Test Results/",import.meta.url));
fs.mkdirSync(outDir+"Screenshots",{recursive:true});fs.mkdirSync(outDir+"Logs",{recursive:true});
const d=await new Builder().forBrowser("chrome").setChromeOptions(new chrome.Options().addArguments("--headless=new","--no-sandbox","--disable-dev-shm-usage")).build(),results=[];
async function run(id,name,fn){const start=Date.now();try{await fn();results.push({id,name,status:"PASS",ms:Date.now()-start});}catch(e){results.push({id,name,status:"FAIL",ms:Date.now()-start,error:String(e)});try{fs.writeFileSync(outDir+"Screenshots/"+id+".png",await d.takeScreenshot(),"base64");}catch{}fs.appendFileSync(outDir+"Logs/selenium.log",id+" "+e+"\n");}}
try{
 await d.get(base);await d.wait(until.elementLocated(By.css("#root")),30000);
 await d.wait(until.elementLocated(By.xpath('//button[contains(normalize-space(.),"Dashboard")]')),30000);
 await run("WEB-001","Live Pages application root",async()=>{if(!(await d.findElement(By.css("body")).getText()).trim())throw Error("Empty page body");});
 await run("WEB-002","Fake News Detector page title",async()=>{const t=await d.getTitle();if(!t.includes("Fake News Detector"))throw Error(t);});
 for(const [i,label] of ["Dashboard","Analyze","Map","History","Saved","Assistant","Profile"].entries())await run("WEB-NAV-"+(i+1),"Navigation "+label,async()=>{const el=await d.wait(until.elementLocated(By.xpath('//button[contains(normalize-space(.),"'+label+'")]')),10000);await d.wait(until.elementIsVisible(el),5000);await el.click();});
 for(const [i,w] of [320,375,414,768,1024,1280,1440].entries())await run("WEB-R-"+(i+1),"Responsive viewport "+w+"px",async()=>{await d.manage().window().setRect({width:w,height:900,x:0,y:0});const overflow=await d.executeScript("return document.documentElement.scrollWidth>document.documentElement.clientWidth+2");if(overflow)throw Error("Horizontal overflow");});
 await run("WEB-RELOAD","Reload preserves application shell",async()=>{await d.navigate().refresh();await d.wait(until.elementLocated(By.css("#root")),10000);await d.wait(until.elementLocated(By.xpath('//button[contains(normalize-space(.),"Dashboard")]')),15000);});
}finally{fs.writeFileSync(outDir+"selenium-results.json",JSON.stringify(results,null,2));await d.quit();}
const failed=results.filter(x=>x.status==="FAIL").length;console.log("Executed "+results.length+" Selenium checks; failed "+failed);if(failed)process.exitCode=1;
