#!/usr/bin/env python3
"""Generates res/layout/widget.xml and src/.../Ids.java.

The month grid needs 42 day cells and the event panel 6 slots; writing that
by hand is error-prone, so both the layout and the matching id arrays are
generated from here. Only RemoteViews-safe classes are used
(FrameLayout, LinearLayout, TextView, ImageView).
"""
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
A = 'android:'
SLOTS = 6

out = []
w = out.append

w('<?xml version="1.0" encoding="utf-8"?>')
w('<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"')
w('    android:id="@+id/root" android:layout_width="match_parent" android:layout_height="match_parent">')
w('  <ImageView android:id="@+id/bg" android:layout_width="match_parent" android:layout_height="match_parent"')
w('      android:src="@drawable/bg_round" android:scaleType="fitXY" android:importantForAccessibility="no" />')
w('  <LinearLayout android:id="@+id/content" android:layout_width="match_parent" android:layout_height="match_parent"')
w('      android:orientation="vertical" android:paddingLeft="16dp" android:paddingRight="14dp"')
w('      android:paddingTop="12dp" android:paddingBottom="10dp">')
# header
w('    <LinearLayout android:id="@+id/header" android:layout_width="match_parent" android:layout_height="26dp"')
w('        android:orientation="horizontal" android:gravity="center_vertical">')
w('      <TextView android:id="@+id/month_title" android:layout_width="0dp" android:layout_height="match_parent"')
w('          android:layout_weight="1" android:gravity="center_vertical" android:paddingLeft="3dp"')
w('          android:textSize="17dp" android:textStyle="bold" android:textColor="#FFFFFFFF"')
w('          android:singleLine="true" android:ellipsize="end" android:text="September" />')
for name, src, desc in (('prev', 'ic_chevron_left', 'prev_month'), ('next', 'ic_chevron_right', 'next_month')):
    w(f'      <ImageView android:id="@+id/{name}" android:layout_width="28dp" android:layout_height="26dp"')
    w(f'          android:paddingLeft="5dp" android:paddingRight="5dp" android:paddingTop="4dp" android:paddingBottom="4dp"')
    w(f'          android:src="@drawable/{src}" android:scaleType="fitCenter" android:visibility="gone"')
    w(f'          android:contentDescription="@string/{desc}" />')
w('    </LinearLayout>')
# body
w('    <LinearLayout android:id="@+id/body" android:layout_width="match_parent" android:layout_height="0dp"')
w('        android:layout_weight="1" android:layout_marginTop="4dp" android:orientation="horizontal">')
# grid
w('      <LinearLayout android:id="@+id/grid" android:layout_width="0dp" android:layout_height="match_parent"')
w('          android:layout_weight="1.2" android:orientation="vertical">')
w('        <LinearLayout android:id="@+id/wdrow" android:layout_width="match_parent" android:layout_height="0dp"')
w('            android:layout_weight="1" android:orientation="horizontal">')
for c in range(7):
    w(f'          <TextView android:id="@+id/wd{c}" android:layout_width="0dp" android:layout_height="match_parent"')
    w(f'              android:layout_weight="1" android:gravity="center" android:textSize="12dp" android:textStyle="bold"')
    w(f'              android:textColor="#FFFFFFFF" android:includeFontPadding="false" android:text="S" />')
w('        </LinearLayout>')
for r in range(6):
    w(f'        <LinearLayout android:id="@+id/r{r}" android:layout_width="match_parent" android:layout_height="0dp"')
    w(f'            android:layout_weight="1" android:orientation="horizontal">')
    for c in range(7):
        i = r * 7 + c
        w(f'          <FrameLayout android:id="@+id/c{i}" android:layout_width="0dp" android:layout_height="match_parent"')
        w(f'              android:layout_weight="1">')
        w(f'            <TextView android:id="@+id/d{i}" android:layout_width="wrap_content" android:layout_height="wrap_content"')
        w(f'                android:layout_gravity="center" android:gravity="center" android:minWidth="20dp"')
        w(f'                android:paddingLeft="3dp" android:paddingRight="3dp" android:paddingTop="1dp" android:paddingBottom="1dp"')
        w(f'                android:textSize="12dp" android:fontFamily="sans-serif-medium" android:textColor="#FFFFFFFF"')
        w(f'                android:includeFontPadding="false" />')
        w(f'            <ImageView android:id="@+id/m{i}" android:layout_width="4dp" android:layout_height="4dp"')
        w(f'                android:layout_gravity="bottom|center_horizontal" android:src="@drawable/dot"')
        w(f'                android:visibility="gone" android:importantForAccessibility="no" />')
        w(f'          </FrameLayout>')
    w('        </LinearLayout>')
w('      </LinearLayout>')
# events
w('      <LinearLayout android:id="@+id/events" android:layout_width="0dp" android:layout_height="match_parent"')
w('          android:layout_weight="1" android:layout_marginLeft="12dp" android:orientation="vertical">')
w('        <TextView android:id="@+id/ev_label" android:layout_width="match_parent" android:layout_height="wrap_content"')
w('            android:paddingLeft="2dp" android:paddingBottom="3dp" android:textSize="11dp" android:textStyle="bold"')
w('            android:textColor="#FFA7A7AC" android:singleLine="true" android:visibility="gone" />')
for k in range(SLOTS):
    w(f'        <LinearLayout android:id="@+id/e{k}" android:layout_width="match_parent" android:layout_height="wrap_content"')
    w(f'            android:orientation="horizontal" android:visibility="gone">')
    w(f'          <LinearLayout android:layout_width="10dp" android:layout_height="match_parent" android:orientation="vertical">')
    w(f'            <ImageView android:id="@+id/lt{k}" android:layout_width="1dp" android:layout_height="5dp"')
    w(f'                android:layout_gravity="center_horizontal" android:src="@drawable/line" android:scaleType="fitXY"')
    w(f'                android:importantForAccessibility="no" />')
    w(f'            <ImageView android:id="@+id/dt{k}" android:layout_width="7dp" android:layout_height="7dp"')
    w(f'                android:layout_gravity="center_horizontal" android:src="@drawable/dot" android:scaleType="fitXY"')
    w(f'                android:importantForAccessibility="no" />')
    w(f'            <ImageView android:id="@+id/lb{k}" android:layout_width="1dp" android:layout_height="0dp"')
    w(f'                android:layout_weight="1" android:layout_gravity="center_horizontal" android:src="@drawable/line"')
    w(f'                android:scaleType="fitXY" android:importantForAccessibility="no" />')
    w(f'          </LinearLayout>')
    w(f'          <LinearLayout android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1"')
    w(f'              android:orientation="vertical" android:paddingLeft="6dp" android:paddingBottom="6dp">')
    w(f'            <TextView android:id="@+id/et{k}" android:layout_width="match_parent" android:layout_height="wrap_content"')
    w(f'                android:textSize="12.5dp" android:fontFamily="sans-serif-medium" android:textColor="#FFFFFFFF"')
    w(f'                android:singleLine="true" android:ellipsize="end" />')
    w(f'            <TextView android:id="@+id/es{k}" android:layout_width="match_parent" android:layout_height="wrap_content"')
    w(f'                android:layout_marginTop="1dp" android:textSize="10.5dp" android:textColor="#FFA7A7AC"')
    w(f'                android:singleLine="true" android:ellipsize="end" />')
    w(f'          </LinearLayout>')
    w(f'        </LinearLayout>')
w('        <TextView android:id="@+id/ev_more" android:layout_width="match_parent" android:layout_height="wrap_content"')
w('            android:paddingLeft="16dp" android:textSize="11dp" android:textColor="#FFA7A7AC"')
w('            android:singleLine="true" android:visibility="gone" />')
w('        <TextView android:id="@+id/ev_empty" android:layout_width="match_parent" android:layout_height="wrap_content"')
w('            android:paddingLeft="2dp" android:paddingTop="2dp" android:textSize="12dp" android:textColor="#FFA7A7AC"')
w('            android:visibility="gone" />')
w('      </LinearLayout>')
w('    </LinearLayout>')
w('  </LinearLayout>')
w('</FrameLayout>')

with open(os.path.join(ROOT, 'res/layout/widget.xml'), 'w') as f:
    f.write('\n'.join(out) + '\n')


def arr(name, prefix, n):
    ids = ', '.join(f'R.id.{prefix}{i}' for i in range(n))
    return f'    static final int[] {name} = {{{ids}}};\n'


java = ['// Generated by tools/gen_layout.py - do not edit.\n',
        'package com.monthcal.widget;\n\n',
        'final class Ids {\n',
        '    private Ids() {}\n',
        arr('WEEKDAY', 'wd', 7),
        arr('ROW', 'r', 6),
        arr('CELL', 'c', 42),
        arr('DAY', 'd', 42),
        arr('MARK', 'm', 42),
        arr('EV', 'e', SLOTS),
        arr('EV_TITLE', 'et', SLOTS),
        arr('EV_SUB', 'es', SLOTS),
        arr('EV_DOT', 'dt', SLOTS),
        arr('EV_LINE_TOP', 'lt', SLOTS),
        arr('EV_LINE_BOTTOM', 'lb', SLOTS),
        '}\n']
with open(os.path.join(ROOT, 'src/com/monthcal/widget/Ids.java'), 'w') as f:
    f.write(''.join(java))
print('ok')
