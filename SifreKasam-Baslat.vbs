Set WshShell = CreateObject("WScript.Shell")
javawPath = """C:\Program Files\Android\Android Studio\jbr\bin\javaw.exe"""
jarPath = """C:\Ai-Projelerim\SifreKasam\composeApp\build\compose\jars\SifreKasam-windows-x64-1.0.0.jar"""
WshShell.Run javawPath & " -jar " & jarPath, 0, False
