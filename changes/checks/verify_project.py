"""Host-side resource and SQLite schema checks. Run: python3 checks/verify_project.py."""
from pathlib import Path
import re, json, sqlite3, xml.etree.ElementTree as ET
from collections import defaultdict
ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / 'app/src/main'
RES = MAIN / 'res'
JAVA = MAIN / 'java/com/homexa/app'
resources = defaultdict(set)
ns = '{http://schemas.android.com/apk/res/android}'
xml_files = list(MAIN.rglob('*.xml'))
for path in xml_files:
    root = ET.parse(path).getroot()
    if path.parent.name == 'values':
        for node in root:
            if node.get('name'):
                resources[node.tag].add(node.get('name'))
    elif path.parent.parent == RES:
        resources[path.parent.name].add(path.stem)
    for node in root.iter():
        value = node.get(ns+'id', '')
        if value.startswith('@+id/'):
            resources['id'].add(value.split('/')[1])
errors=[]
for f in xml_files:
    for kind,name in re.findall(r'(?<![\w:])@(string|style|layout|color|drawable|dimen|id)/([\w.]+)', f.read_text()):
        if name not in resources[kind]: errors.append(f'{f.name}: missing {kind}/{name}')
for f in JAVA.rglob('*.java'):
    for kind,name in re.findall(r'(?<![\w.])R\.(string|style|layout|color|drawable|dimen|id)\.([\w]+)',f.read_text()):
        if name not in {n.replace('.','_') for n in resources[kind]}: errors.append(f'{f.name}: missing R.{kind}.{name}')
assert not errors, '\n'.join(errors)
print(f'PASS: {len(xml_files)} XML documents parsed; app resource references resolved.')

# Evaluate the actual Java schema constants (simple literal/string concatenation).
source=(JAVA/'data/DatabaseHelper.java').read_text()
booking=(JAVA/'models/Booking.java').read_text()
def strip_comments(s):
    return re.sub(r'//[^\n]*|/\*.*?\*/','',s,flags=re.S)
expressions = dict(re.findall(r'(?:static final String)\s+(\w+)\s*=\s*(.*?);', strip_comments(source+'\n'+booking),re.S))
def val(name):
    return ''.join(json.loads(t) if t.startswith('"') else val(t.split('.')[-1]) for t in re.findall(r'"(?:\\.|[^"\\])*"|[\w.]+',expressions[name]))
schema=[val(x) for x in ('CREATE_TABLE_USERS','CREATE_TABLE_BOOKINGS','CREATE_INDEX_BOOKINGS_USER')]
upgrade=[val('CREATE_PROVIDERS')]+re.findall(r'db.execSQL\("([^"]+)"\);',source)
strings={x.get('name'):x.text for x in ET.parse(RES/'values/strings.xml').getroot() if x.tag=='string'}
seed=(JAVA/'data/SampleData.java').read_text()
rows=[]
for match in re.finditer(r'insert\(context, db, (\d+), (R.string.[\w]+), (R.string.[\w]+), (R.string.[\w]+), (R.string.[\w]+), (R.string.[\w]+), (R.string.[\w]+), (\d+)\);',seed):
    id,cat,name,rating,experience,price,description,avatar=match.groups()
    get=lambda k: strings[k.split('.')[-1]]
    rows.append((int(id),get(name),get(cat),float(get(rating)),int(re.sub(r'\D','',get(experience))),int(re.sub(r'\D','',get(price))),get(description),int(avatar)))
assert len(rows)==15
def migrate(db):
    for statement in upgrade: db.execute(statement)
    db.executemany('INSERT INTO providers VALUES (?,?,?,?,?,?,?,?)',rows)
def insert_user(db,email):
    return db.execute("INSERT INTO users(full_name,email,phone,password_hash,password_salt) VALUES ('Test',?,'03001234567','test_hash','salt')",(email,)).lastrowid
def insert_booking(db,uid,token=None,price=1650,status='Pending',v2=True):
    cols='user_id,service_category,provider_name,booking_date,booking_time,address,estimated_price,status'
    params=[uid,'Electrician','Ahmed Electric Services','20 Dec 2026','10:00 AM','Test address',price,status]
    if v2: cols+=',request_token'; params.append(token)
    return db.execute(f"INSERT INTO bookings({cols}) VALUES ({','.join('?'*len(params))})",params).lastrowid
def reject(fn):
    try: fn()
    except sqlite3.IntegrityError: return
    raise AssertionError('Expected integrity error')
# Test fresh creation and a v1 -> v2 upgrade with existing rows.
for existing in [False,True]:
    db=sqlite3.connect(':memory:')
    db.execute('PRAGMA foreign_keys=ON')
    for statement in schema: db.execute(statement)
    if existing:
        uid=insert_user(db,'old@example.test')
        old=insert_booking(db,uid,v2=False)
    migrate(db)
    assert db.execute('SELECT count(*) FROM providers').fetchone()[0]==15
    assert db.execute('SELECT count(DISTINCT category) FROM providers').fetchone()[0]==5
    if existing:
        assert db.execute('SELECT booking_id FROM bookings WHERE user_id=?',(uid,)).fetchone()==(old,)
    a=insert_user(db,'alice@example.test')
    b=insert_user(db,'bob@example.test')
    reject(lambda:insert_user(db,'ALICE@example.test'))
    first=insert_booking(db,a,'request-1')
    reject(lambda:insert_booking(db,a,'request-1'))
    insert_booking(db,b,'request-1')
    reject(lambda:insert_booking(db,999999,'unknown'))
    reject(lambda:insert_booking(db,a,'negative',price=-1))
    reject(lambda:insert_booking(db,a,'invalid',status='Fake'))
    assert db.execute('SELECT booking_id FROM bookings WHERE user_id=?',(a,)).fetchall()==[(first,)]
    assert db.execute('SELECT booking_id FROM bookings WHERE booking_id=? AND user_id=?',(first,b)).fetchone() is None
    assert db.execute('PRAGMA foreign_key_check').fetchall()==[]
    assert db.execute('PRAGMA integrity_check').fetchone()==('ok',)
    print('PASS:', 'v1 -> v2 migration preserves existing user/booking data' if existing else 'fresh v2 schema and provider seeding', '; duplicate email/token, foreign key, status/price checks and user-scoped lookup')
    db.close()
print('Host-side checks completed. Android build and runtime require Android Studio/SDK.')
