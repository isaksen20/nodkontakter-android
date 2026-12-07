#!/usr/bin/env python3
"""Validate generated translations without changing source files or requiring Android."""
from pathlib import Path
import re,json,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[2]
HERE=Path(__file__).resolve().parent
source=json.loads((HERE/'source.json').read_text())
english=(HERE/'en.txt').read_text().splitlines()
assert len(source)==len(english)
base=ROOT/'app/src/main/res'
def read(path):
    entries=ET.parse(path).getroot().findall('string')
    result={e.attrib['name']:e.text or '' for e in entries}
    assert len(entries)==len(result),f'Duplicate keys: {path}'
    return result
original=read(base/'values/strings.xml')
locales=['nb','nn','no','de','es','sv','da','fi','is','pt','b+zh+Hans','ja','fr']
needed={e.attrib['name'] for e in ET.parse(base/'values/strings.xml').getroot().findall('string') if e.attrib.get('translatable')!='false'}
for locale in locales:
    translated=read(base/f'values-{locale}/strings.xml')
    assert needed<=translated.keys(),(locale,'missing keys',needed-translated.keys())
    for key in needed:
        assert translated[key],(locale,key,'empty translation')
        assert sorted(re.findall(r'%\d+\$s',original[key]))==sorted(re.findall(r'%\d+\$s',translated[key])),(locale,key,'format mismatch')
        assert 'prototyp' not in translated[key].lower(),(locale,key,'prototype label')
    expected='Nødkontakter' if locale in ('nb','nn','no') else 'Emergency contacts'
    assert translated['app_name']==expected,(locale,'incorrect app name')
assert original['app_name']=='Emergency contacts'
alarm_original=read(base/'values/alarm_strings.xml')
for locale in locales:
    translated=read(base/f'values-{locale}/alarm_strings.xml')
    assert translated.keys()==alarm_original.keys(),(locale,'missing alarm strings')
    for key,value in translated.items():
        assert value and sorted(re.findall(r'%\d+\$s',value))==sorted(re.findall(r'%\d+\$s',alarm_original[key])),(locale,key)
        assert key not in original,(key,'duplicate string resource across catalogs')
# Reviewable translation sources and committed Android resources must stay in sync.
import subprocess,sys,tempfile
paths=[*base.glob('values*/*strings.xml'),ROOT/'app/src/main/java/no/nodkontakter/language/LegacyMessages.kt']
before={p:p.read_bytes() for p in paths}
# Run generator in an isolated copy: validation never mutates the working tree.
import shutil
with tempfile.TemporaryDirectory() as temp:
    copy=Path(temp)
    shutil.copytree(HERE,copy/'scripts/localization')
    (copy/'app/src/main/res').mkdir(parents=True)
    (copy/'app/src/main/java/no/nodkontakter/language').mkdir(parents=True)
    subprocess.run([sys.executable,str(copy/'scripts/localization/generate.py')],check=True)
    for path,value in before.items():
        assert (copy/path.relative_to(ROOT)).read_bytes()==value,f'Run localization/generate.py: {path}'
print('All 12 selectable languages: complete resources, valid placeholders, system-based names and synchronized generation.')
