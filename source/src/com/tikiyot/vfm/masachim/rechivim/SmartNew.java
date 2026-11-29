package com.tikiyot.vfm;

// מבנה 314 (המשתמש, 29.11.2026, על "➕ רשימה חכמה": "למה לסבך. בהוספת רשימה חכמה פשוט הוסף רשימה חכמה… ושיהיה אפשרי כמו שהיה
// כל הזמן לפני השינויים האחרונים" · "ב — בהוספת רשימה חכמה לחלון המרכזי. רק בחיפוש נשאר כמו שזה כעת. התוכן אמור להיות לכאורה
// שווה, הצורה שונה"): הטופס של רשימה חכמה חדשה חוזר — חלון אחד, במקום שעומדים בו. התוכן — מאותם חלקים כמו חלונית החיפוש
// (השורה, SmartForm.Parts, PanelTools: לטעון, מיון, תצוגה, סימנים), והשמירה — באותו כלל (SmartForm.written, orAll, noKind).
// כפולים — בראש הטופס, כמו בטופס הקודם (מ0.28). אחראי: הטופס. אסור לו: לשמור בעצמו — DbVerbsUi.makeSmart, דרך המנהל.

import android.app.Activity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

final class SmartNew {

    private SmartNew() { }

    /** רשימה חכמה חדשה בתוך in (0 — הבית) של האופן mode. */
    static void show(final Activity a, final String mode, final long in) {
        final LinearLayout box = Ui.form(a);
        box.addView(Ui.label(a, Words.Find.NEW_NAME));
        final EditText name = Ui.field(a, "", Words.Short.NAME_HINT);
        box.addView(name);
        box.addView(Ui.label(a, Words.Find.NEW_WORDS));
        final EditText words = Ui.field(a, "", Words.Find.HINT);
        box.addView(SmartForm.fieldRow(a, words));
        final SmartForm.Parts parts = new SmartForm.Parts(a, Words.Find.ALL_DRIVES);
        final Sort srt = Sort.forSearch(true, "", null);
        final String[] view = {""};
        final TextView chosen = Ui.info(a);
        final Runnable say = new Runnable() {
            @Override public void run() { chosen.setText(Words.Find.chosen(srt.by, view[0])); }
        };
        say.run();
        parts.addTo(a, box);
        box.addView(PanelTools.row(a, mode, new PanelTools.Host() {
            @Override public void load(String c, String s, String v) {
                String[] sp = SmartLists.split(c);
                parts.reload(a, sp[0]);
                words.setText(sp[1]);
                if (s != null && !s.isEmpty()) srt.prefer(s);
                if (v != null && !v.isEmpty()) view[0] = v;
                say.run();
            }
            @Override public void sort() { SortUi.menu(a, srt, say); }
            @Override public void view() {
                Ui.options(a, Words.Views.TITLE, FolderView.MODES, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        view[0] = FolderView.MODES[w];
                        say.run();
                    }
                });
            }
            @Override public void saveAs() { }
            @Override public Runnable saveHere() { return null; }
            @Override public String hereLabel() { return ""; }
        }, false));
        box.addView(chosen);
        Ui.formHeader(new Ui.Header() {                                      // כפולים — בראש הטופס, כמו בטופס הקודם
            @Override public View build(final Runnable close) {
                Button b = new Button(a);
                b.setText(Words.Find.NEW_DUPS);
                b.setAllCaps(false);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        close.run();
                        DbVerbsUi.newDups(a, mode, in);
                    }
                });
                return b;
            }
        });
        Ui.askForm(a, Words.Find.NEW_SMART_TITLE, box, new Runnable() {
            @Override
            public void run() {
                String n = name.getText().toString().trim();
                if (n.isEmpty()) {
                    Ui.toast(a, Words.NEED_NAME);
                    Ui.keepFormOpen();
                    return;
                }
                if (parts.noKind()) {                                         // אותו כלל כמו בחלונית (SearchSave.noKind)
                    Ui.toast(a, Words.Kinds.NONE_PICKED);
                    Ui.keepFormOpen();
                    return;
                }
                DbSmartForm.Result r = new DbSmartForm.Result();
                r.name = n;
                r.cond = SmartLists.orAll(SmartForm.written(parts, words.getText().toString()));   // ריק — כל הקבצים (מבנה 294)
                r.sort = srt.by;
                r.view = view[0];
                DbVerbsUi.makeSmart(a, mode, in, r, new DbVerbsUi.Made() {
                    @Override public void ok(long id) { if (a instanceof DbListScreen) ((DbListScreen) a).reload(); }
                });
            }
        });
    }
}
