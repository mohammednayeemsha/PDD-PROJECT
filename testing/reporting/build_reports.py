from pathlib import Path
import csv
from openpyxl import Workbook
from openpyxl.styles import Font,PatternFill,Alignment
root=Path(__file__).resolve().parents[2]; out=root/'Test Results'/'Excel'; out.mkdir(parents=True,exist_ok=True)
rows=list(csv.DictReader((root/'testing'/'test-catalogue.csv').open(encoding='utf-8')))
for filename,suite,title in [('Appium_Android_Test_Report.xlsx','Appium Android','Android'),('Selenium_Web_Test_Report.xlsx','Selenium Web','Web'),('Security_Vulnerability_Report.xlsx','Security','Security'),('Baseline_Load_Test_Report.xlsx','Load','Load')]:
 wb=Workbook(); ws=wb.active; ws.title=title; ws.append(['Test ID','Test Case','Category','Expected Result','Status','Evidence'])
 for r in rows:
  if r['suite']==suite: ws.append([r['id'],r['title'],r['type'],r['expected'],'NOT RUN','Pending execution'])
 for c in ws[1]: c.font=Font(bold=True,color='FFFFFF'); c.fill=PatternFill('solid',fgColor='17365D'); c.alignment=Alignment(wrap_text=True)
 for i,w in enumerate([16,58,22,64,16,32],1): ws.column_dimensions[chr(64+i)].width=w
 ws.freeze_panes='A2'; ws.auto_filter.ref=ws.dimensions; wb.save(out/filename)
print(f'Generated 4 Excel reports from {len(rows)} planned cases; none are marked PASS.')
