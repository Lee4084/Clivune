#!/usr/bin/env python3
"""Capture actual emulator screens. Requires an already-built debug APK and adb.
Explicitly uses the isolated fictional debug journal, never the user's normal journal.
"""
import os, subprocess, time, xml.etree.ElementTree as ET
from pathlib import Path
ADB = os.environ.get('ADB', '/Users/mac/Library/Android/sdk/platform-tools/adb')
SERIAL = os.environ.get('ANDROID_SERIAL', 'emulator-5556')
OUT = Path('docs/verification/screenshots'); OUT.mkdir(parents=True, exist_ok=True)
def adb(*args, binary=False):
    return subprocess.check_output([ADB, '-s', SERIAL, *args]) if binary else subprocess.check_output([ADB, '-s', SERIAL, *args], text=True)
def tree(require_app=True):
    for attempt in range(6):
        result=adb('shell','uiautomator','dump','/sdcard/clivune-window.xml')
        if 'dumped' in result:
            root=ET.fromstring(adb('exec-out','cat','/sdcard/clivune-window.xml'))
            if not require_app or any(n.get('package')=='com.example.clivune' for n in root.iter('node')) or attempt==5: return root
        time.sleep(1)
    raise RuntimeError('No active UI hierarchy')
def click(label, prefix=False):
    for attempt in range(4):
        nodes=list(tree().iter('node'))
        for node in nodes:
            values=[node.get('text',''),node.get('content-desc','')]
            if any((v.startswith(label) if prefix else v == label) for v in values):
                import re
                x1,y1,x2,y2=map(int,re.findall(r'\d+',node.get('bounds')))
                adb('shell','input','tap',str((x1+x2)//2),str((y1+y2)//2));time.sleep(.5);return
        adb('shell','input','swipe','350','1200','350','350','350')
    raise RuntimeError('Missing control: '+label)
def capture(name):
    tree(require_app=False);time.sleep(1);(OUT/(name+'.png')).write_bytes(adb('exec-out','screencap','-p',binary=True));print(name,flush=True)
def launch(page):
    adb('shell','am','start','-W','-f','0x10008000','-n','com.example.clivune/.MainActivity','--ez','demo','true','--es','page',page)
    time.sleep(3)
if __name__=='__main__':
    adb('shell','setprop','debug.hwui.drawing_enabled','1')
    adb('shell','settings','put','system','font_scale','1.0')
    launch('P02');capture('P02-carousel')
    adb('shell','input','swipe','350','1150','350','650','350');capture('P02-carousel-scrolled')
    launch('P02');click('Grid view');capture('P02-grid')
    click('List view');capture('P02-list')
    click('Carousel')
    click('Filters');capture('M01-filters')
    adb('shell','input','keyevent','4')
    for page in ['P01','P03','P04','P05','P06','P07','P08','P09','P10','P11','P12','P13','P14']:
        launch(page);capture(page)
    launch('P05');click('Back');capture('M02-draft')
    launch('P09');click('November 2026');capture('M07-month')
    launch('P11');click('Date unknown',prefix=True);capture('M10-undated')
    launch('P10');click('Save image');capture('system-create-png-or-unavailable')
    adb('shell','input','keyevent','4')
    launch('P10');click('Share');capture('system-sharesheet')
    adb('shell','input','keyevent','4')
    launch('P13');click('Light');launch('P02');capture('P02-light')
    launch('P13');click('Dark')
    adb('shell','settings','put','system','font_scale','2.0')
    launch('P05');capture('P05-font200')
    launch('P11');capture('P11-font200')
    adb('shell','settings','put','system','font_scale','1.0')
    adb('shell','settings','put','system','accelerometer_rotation','0')
    adb('shell','settings','put','system','user_rotation','1')
    launch('P05');capture('P05-landscape')
    adb('shell','settings','put','system','user_rotation','0')
    launch('P05');click('Back');click('Discard');launch('P02')
