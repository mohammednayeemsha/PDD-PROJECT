import os,time,unittest
from appium import webdriver
from appium.options.android import UiAutomator2Options
from appium.webdriver.common.appiumby import AppiumBy
class AndroidSmoke(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  o=UiAutomator2Options();o.platform_name="Android";o.automation_name="UiAutomator2";o.app_package=os.getenv("APP_PACKAGE","com.aistudio.fakenewsdetector.vtxqkr");o.app_activity=os.getenv("APP_ACTIVITY","com.example.MainActivity")
  cls.d=webdriver.Remote(os.getenv("APPIUM_URL","http://127.0.0.1:4723"),options=o);cls.d.implicitly_wait(3)
 @classmethod
 def tearDownClass(cls):
  if hasattr(cls,"d"):cls.d.quit()
 def wait(self,t):
  end=time.time()+40
  while time.time()<end:
   a=self.d.find_elements(AppiumBy.ANDROID_UIAUTOMATOR,f'new UiSelector().textContains("{t}")')
   if a:return a[0]
   time.sleep(.5)
  self.fail("Not visible: "+t)
 def test_home(self):self.wait("Home")
 def test_map(self):self.wait("Map").click();self.assertTrue(self.d.page_source)
 def test_history(self):self.wait("History").click();self.assertTrue(self.d.page_source)
 def test_assistant(self):self.wait("Assistant").click();self.assertTrue(self.d.page_source)
 def test_return_home(self):self.wait("Home").click();self.wait("Home")
 def test_navigation_stability(self):
  for t in ["Map","History","Assistant","Home"]:self.wait(t).click();self.assertTrue(self.d.page_source)
 def test_no_crash_dialog(self):
  s=self.d.page_source.lower();self.assertNotIn("keeps stopping",s);self.assertNotIn("isn't responding",s)
 def test_dashboard_content(self):self.wait("Home");self.assertTrue(self.d.find_elements(AppiumBy.CLASS_NAME,"android.widget.TextView"))
if __name__=="__main__":unittest.main(verbosity=2)
