import os
R='/home/claude/lifa-android/app/src/main/res/'
def w(p,s):
    os.makedirs(os.path.dirname(R+p),exist_ok=True); open(R+p,'w',encoding='utf-8').write('<?xml version="1.0" encoding="utf-8"?>\n'+s.strip()+'\n')
NS='xmlns:android="http://schemas.android.com/apk/res/android"'
# 顏色：白天／晚上
light=dict(wg_bg='#FFFDF4',wg_tea='#DDF1EA',wg_note='#FFF0C4',wg_row='#FFFFFF',wg_ink='#5B4636',wg_ink2='#8A715B',wg_line='#E4D8BE',wg_mint='#17B3A3',wg_on_mint='#FFFFFF',wg_ice='#CDEEF4',wg_on_ice='#0B4C52',wg_star='#FFCF4A',wg_on_star='#5A4300',wg_leaf='#5FB85A',wg_soft='#EFE7D2')
night=dict(wg_bg='#302A45',wg_tea='#2C3F4C',wg_note='#453C57',wg_row='#3B3454',wg_ink='#F6EEDC',wg_ink2='#C6B9D2',wg_line='#574D70',wg_mint='#3CC7B5',wg_on_mint='#1E2A33',wg_ice='#3E6D7A',wg_on_ice='#E8FBFF',wg_star='#FFD766',wg_on_star='#4A3700',wg_leaf='#7CCB74',wg_soft='#443C5C')
for folder,d in (('values',light),('values-night',night)):
    w(folder+'/widget_colors.xml','<resources>\n'+''.join(f'    <color name="{k}">{v}</color>\n' for k,v in d.items())+'</resources>')
def shape(name,color,r,extra=''):
    w(f'drawable/{name}.xml',f'<shape {NS} android:shape="rectangle">\n    <solid android:color="@color/{color}" />\n    <corners android:radius="{r}dp" />\n{extra}</shape>')
shape('widget_bg','wg_bg',28); shape('widget_tea_bg','wg_tea',28); shape('widget_aff_bg','wg_note',20); shape('widget_row','wg_row',21)
shape('widget_btn_mint','wg_mint',22); shape('widget_btn_ice','wg_ice',22); shape('widget_btn_wood','wg_star',22); shape('widget_btn_row','wg_row',22)
w('drawable/widget_chk_off.xml',f'<shape {NS} android:shape="oval">\n    <solid android:color="@color/wg_bg" />\n    <stroke android:width="3dp" android:color="@color/wg_line" />\n    <size android:width="28dp" android:height="28dp" />\n</shape>')
w('drawable/ic_widget_check.xml',f'<vector {NS} android:width="28dp" android:height="28dp" android:viewportWidth="28" android:viewportHeight="28">\n    <path android:fillColor="@color/wg_leaf" android:pathData="M14,14m-14,0a14,14 0 1,1 28,0a14,14 0 1,1 -28,0" />\n    <path android:strokeColor="#FFFFFF" android:strokeWidth="3.4" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="M8.4,14.4 L12.4,18.3 L19.8,10.2" />\n</vector>')
w('drawable/widget_progress.xml',f'''<layer-list {NS}>
    <item android:id="@android:id/background">
        <shape android:shape="rectangle"><solid android:color="@color/wg_soft" /><corners android:radius="4dp" /></shape>
    </item>
    <item android:id="@android:id/progress">
        <clip><shape android:shape="rectangle"><solid android:color="@color/wg_leaf" /><corners android:radius="4dp" /></shape></clip>
    </item>
</layer-list>''')
def tv(id_,text,size,color='wg_ink',w_='wrap_content',h='wrap_content',extra='',bold=True):
    i=f'\n        android:id="@+id/{id_}"' if id_ else ''
    b='\n        android:textStyle="bold"' if bold else ''
    return f'''<TextView{i}
        android:layout_width="{w_}"
        android:layout_height="{h}"
        android:text="{text}"
        android:textColor="@color/{color}"
        android:textSize="{size}sp"{b}{extra} />'''
def btn(id_,text,bg,fg,first=False):
    m='' if first else '\n        android:layout_marginStart="7dp"'
    return tv(id_,text,13,fg,'0dp','42dp',f'\n        android:layout_weight="1"{m}\n        android:background="@drawable/{bg}"\n        android:gravity="center"\n        android:maxLines="1"')
# 1. 快速
w('layout/widget_lifa_quick.xml',f'''<LinearLayout {NS}
    android:id="@+id/widget_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/widget_bg"
    android:orientation="vertical"
    android:padding="13dp">

    {tv('widget_affirmation','我已經被好好地接住了。',14,'wg_ink','match_parent','0dp',"""
        android:layout_weight="1"
        android:background="@drawable/widget_aff_bg"
        android:ellipsize="end"
        android:gravity="center_vertical"
        android:maxLines="3"
        android:paddingStart="14dp"
        android:paddingEnd="14dp" """)}

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="8dp"
        android:gravity="center_vertical"
        android:orientation="horizontal">

        <ImageView android:id="@+id/widget_ic_bells" android:layout_width="20dp" android:layout_height="20dp" android:contentDescription="鈴錢" />
        {tv('widget_bells','0',14,extra=chr(10)+'        android:layout_marginStart="4dp"')}
        <ImageView android:id="@+id/widget_ic_seals" android:layout_width="20dp" android:layout_height="20dp" android:layout_marginStart="12dp" android:contentDescription="星輝印章" />
        {tv('widget_seals','0',14,extra=chr(10)+'        android:layout_marginStart="4dp"')}
        {tv('widget_savings','NT$0',12,'wg_ink2','0dp','wrap_content',"""
        android:layout_weight="1"
        android:ellipsize="end"
        android:gravity="end"
        android:maxLines="1" """)}
    </LinearLayout>

    <ProgressBar
        android:id="@+id/widget_savings_bar"
        style="@android:style/Widget.ProgressBar.Horizontal"
        android:layout_width="match_parent"
        android:layout_height="8dp"
        android:layout_marginTop="5dp"
        android:max="100"
        android:progress="0"
        android:progressDrawable="@drawable/widget_progress" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="9dp"
        android:orientation="horizontal">

        {btn('widget_btn_starter','5 分鐘起步','widget_btn_mint','wg_on_mint',True)}
        {btn('widget_btn_low','低電量','widget_btn_ice','wg_on_ice')}
        {btn('widget_btn_ledger','記一筆','widget_btn_wood','wg_on_star')}
    </LinearLayout>
</LinearLayout>''')
# 2. 霖蘅
w('layout/widget_her.xml',f'''<LinearLayout {NS}
    android:id="@+id/her_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/widget_tea_bg"
    android:orientation="vertical"
    android:padding="13dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:gravity="center_vertical"
        android:orientation="horizontal">

        <ImageView
            android:id="@+id/her_face"
            android:layout_width="62dp"
            android:layout_height="62dp"
            android:contentDescription="霖蘅" />

        <LinearLayout
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_marginStart="12dp"
            android:layout_weight="1"
            android:orientation="vertical">

            {tv('her_name','霖蘅',15)}
            {tv('her_line','泡了桂花烏龍，第二泡最好喝，所以她在等你。',13,'wg_ink','match_parent','wrap_content',"""
        android:layout_marginTop="2dp"
        android:ellipsize="end"
        android:lineSpacingExtra="2dp"
        android:maxLines="3" """,bold=False)}
        </LinearLayout>
    </LinearLayout>

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="8dp"
        android:orientation="horizontal">

        {btn('her_pour','倒一杯茶','widget_btn_row','wg_ink',True)}
        {btn('her_open','茶話','widget_btn_mint','wg_on_mint')}
    </LinearLayout>
</LinearLayout>''')
# 3/4. 清單（今天三件、毛孩）
def make_list(name,title,items):
    rows=''
    for i in range(1,5):
        rows+=f'''
    <LinearLayout
        android:id="@+id/list_row{i}"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_marginTop="6dp"
        android:layout_weight="1"
        android:background="@drawable/widget_row"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingStart="8dp"
        android:paddingEnd="12dp">

        <ImageView android:id="@+id/list_chk{i}" android:layout_width="28dp" android:layout_height="28dp" android:src="@drawable/widget_chk_off" android:contentDescription="做完了" />
        {tv(f'list_txt{i}',items[i-1],14,'wg_ink','0dp','wrap_content',"""
        android:layout_marginStart="10dp"
        android:layout_weight="1"
        android:ellipsize="end"
        android:maxLines="1" """)}
        {tv(f'list_tag{i}','',11,'wg_ink2',extra=chr(10)+'        android:maxLines="1"',bold=False)}
    </LinearLayout>
'''
    w(f'layout/{name}.xml',f'''<LinearLayout {NS}
    android:id="@+id/list_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/widget_bg"
    android:orientation="vertical"
    android:padding="12dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingStart="4dp"
        android:paddingEnd="4dp">

        <ImageView android:id="@+id/list_icon" android:layout_width="24dp" android:layout_height="24dp" android:contentDescription="Lifa" />
        {tv('list_title',title,15,'wg_ink','0dp','wrap_content',"""
        android:layout_marginStart="7dp"
        android:layout_weight="1"
        android:maxLines="1" """)}
        {tv('list_note','0/3',13,'wg_ink2')}
    </LinearLayout>
{rows}
    {tv('list_empty','今天都做完了。剩下的時間是你的。',14,'wg_ink2','match_parent','0dp',"""
        android:layout_weight="1"
        android:gravity="center"
        android:visibility="gone" """,bold=False)}
</LinearLayout>''')
make_list('widget_list','今天三件',['喝一杯水','摸摸貓咪','畫三條線','深呼吸三次'])
make_list('widget_list_pets','毛孩',['換水','補飼料','清貓砂','補提摩西草'])
def info(name,desc,layout,mw,mh,cw,ch):
    w(f'xml/{name}.xml',f'''<appwidget-provider {NS}
    android:description="@string/{desc}"
    android:initialLayout="@layout/{layout}"
    android:previewLayout="@layout/{layout}"
    android:minWidth="{mw}dp"
    android:minHeight="{mh}dp"
    android:minResizeWidth="{min(mw,180)}dp"
    android:minResizeHeight="{min(mh,110)}dp"
    android:targetCellWidth="{cw}"
    android:targetCellHeight="{ch}"
    android:resizeMode="horizontal|vertical"
    android:updatePeriodMillis="1800000"
    android:widgetCategory="home_screen" />''')
info('lifa_quick_widget_info','widget_description','widget_lifa_quick',250,110,4,2)
info('widget_her_info','widget_her_desc','widget_her',220,110,4,2)
info('widget_today_info','widget_today_desc','widget_list',220,160,4,3)
info('widget_pets_info','widget_pets_desc','widget_list_pets',220,160,4,3)
p=R+'values/strings.xml'; s=open(p,encoding='utf-8').read()
s=s.replace('<string name="widget_label">Lifa 掌機小工具</string>','<string name="widget_label">Lifa 快速鍵</string>')
if 'widget_her_label' not in s:
    s=s.replace('</resources>','''    <string name="widget_her_label">霖蘅</string>
    <string name="widget_her_desc">她現在在做什麼，可以直接倒一杯茶</string>
    <string name="widget_today_label">今天三件</string>
    <string name="widget_today_desc">不用打開 App，點圈圈就蓋章</string>
    <string name="widget_pets_label">毛孩清單</string>
    <string name="widget_pets_desc">水、飼料、貓砂，做了就勾</string>
</resources>''')
open(p,'w',encoding='utf-8').write(s)
m='/home/claude/lifa-android/app/src/main/AndroidManifest.xml'; s=open(m,encoding='utf-8').read()
if '.widget.HerWidget' not in s:
    add=''
    for cls,lab,inf in (('HerWidget','widget_her_label','widget_her_info'),('TodayWidget','widget_today_label','widget_today_info'),('PetsWidget','widget_pets_label','widget_pets_info')):
        add+=f'''
        <receiver
            android:name=".widget.{cls}"
            android:exported="true"
            android:label="@string/{lab}">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/{inf}" />
        </receiver>
'''
    s=s.replace('    </application>',add+'    </application>')
    open(m,'w',encoding='utf-8').write(s)
