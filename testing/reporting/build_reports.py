from pathlib import Path
import csv,json
from openpyxl import Workbook
from openpyxl.styles import Font,PatternFill,Alignment
root=Path(__file__).resolve().parents[2]; out=root/'Test Results'/'Excel'; out.mkdir(parents=True,exist_ok=True)
rows=list(csv.DictReader((root/'testing'/'test-catalogue.csv').open(encoding='utf-8')))
actual={}
for filename in ['selenium-results.json','appium-results.json']:
 p=root/'Test Results'/filename
 if p.exists():
  try:
   for item in json.loads(p.read_text()): actual[item['id']]=(item.get('status','NOT RUN'),filename)
  except Exception as e: print(f'Warning: cannot parse {p}: {e}')
for filename,suite,title in [('Appium_Android_Test_Report.xlsx','Appium Android','Android'),('Selenium_Web_Test_Report.xlsx','Selenium Web','Web'),('Security_Vulnerability_Report.xlsx','Security','Security'),('Baseline_Load_Test_Report.xlsx','Load','Load')]:
 wb=Workbook();ws=wb.active;ws.title=title
 ws.append(['Test ID','Test Case','Category','Expected Result','Status','Evidence'])
 for r in rows:
  if r['suite']==suite:
   status,evidence=actual.get(r['id'],('NOT RUN','Not executed'))
   ws.append([r['id'],r['title'],r['type'],r['expected'],status,evidence])
 for c in ws[1]:c.font=Font(bold=True,color='FFFFFF');c.fill=PatternFill('solid',fgColor='17365D');c.alignment=Alignment(wrap_text=True)
 for i,w in enumerate([16,58,22,64,16,32],1):ws.column_dimensions[chr(64+i)].width=w
 ws.freeze_panes='A2';ws.auto_filter.ref=ws.dimensions
 wb.save(out/filename)
print(f'Generated 4 Excel workbooks from {len(rows)} catalogue cases. Executed statuses only are mapped; remaining cases are NOT RUN.')
