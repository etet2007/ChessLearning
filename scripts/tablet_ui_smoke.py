"""Installed-APK UI checks using emulator display overrides; restores settings on exit."""
import subprocess,pathlib,sys,time
serial=sys.argv[1] if len(sys.argv) > 1 else 'emulator-5556'
if not serial.startswith('emulator-'):
    raise SystemExit('This script only changes emulator display settings.')
root=pathlib.Path(__file__).resolve().parents[1] / 'docs/screenshots/tablet'
root.mkdir(parents=True,exist_ok=True)
def adb(*args):
    p=subprocess.run(['adb','-s',serial,*args],text=True,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,check=True)
    return p.stdout
size=adb('shell','wm','size'); density=adb('shell','wm','density'); font=adb('shell','settings','get','system','font_scale').strip()
def restore(metric,value):
    override=next((x.split(': ',1)[1] for x in value.splitlines() if x.startswith('Override')), 'reset')
    adb('shell','wm',metric,override)
try:
    for name,dimensions,dpi,scale in [('portrait','1600x2560','320','1.0'),('landscape','2560x1600','320','1.0'),('narrow','1000x2000','320','1.0'),('large-font','1600x2560','320','1.3')]:
        adb('shell','am','force-stop','com.chesslearning')
        adb('shell','wm','size',dimensions); adb('shell','wm','density',dpi)
        adb('shell','settings','put','system','font_scale',scale)
        time.sleep(1)
        adb('shell','am','force-stop','com.chesslearning')
        result=adb('shell','am','instrument','-w','-e','class','com.chesslearning.AdaptiveUiTest','com.chesslearning.test/androidx.test.runner.AndroidJUnitRunner')
        (root/f'{name}-test.txt').write_text(result)
        print(name,result[-350:],flush=True)
        if 'OK (1 test)' not in result: raise RuntimeError(f'{name} failed')
        target=root/name;target.mkdir(exist_ok=True)
        for filename in adb('shell','ls','/sdcard/Android/data/com.chesslearning/files').splitlines():
            if filename.startswith('tablet-'):
                adb('pull',f'/sdcard/Android/data/com.chesslearning/files/{filename}',str(target/filename))
    adb('shell','wm','size','2560x1600'); adb('shell','settings','put','system','font_scale','1.0')
    result=adb('shell','am','instrument','-w','-e','class','com.chesslearning.GameUiTest','com.chesslearning.test/androidx.test.runner.AndroidJUnitRunner')
    (root/'landscape-game-test.txt').write_text(result)
    print('landscape-game',result[-350:],flush=True)
    if 'OK (4 tests)' not in result: raise RuntimeError('game failed')
    for name in ['computer-hint','computer-replay']:
        adb('pull',f'/sdcard/Android/data/com.chesslearning/files/{name}.png',str(root/f'landscape-{name}.png'))
finally:
    restore('size',size);restore('density',density)
    if font=='null':adb('shell','settings','delete','system','font_scale')
    else:adb('shell','settings','put','system','font_scale',font)
