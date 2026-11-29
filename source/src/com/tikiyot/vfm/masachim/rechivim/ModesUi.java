package com.tikiyot.vfm;

// מבנה 322 (המשתמש, 29.11.2026: "וגם שינוי שם ומחיקה של אופן"): ניהול האופנים מהמסך — בוחרים אופן, ואז "✏ שינוי שם" או "🗑 מחיקה".
// שתיהן שורות של פקודה, דרך המנהל: עדכן אופן "<שם>" /שם:"<חדש>" · בטל אופן "<שם>" — אותם כללים וסירובים כמו בקובץ פקודות (האופן
// הפתוח ו"שמור לתוכנה" — מסורבים שם, בנוסח שלהם). אחראי: הבחירה, השאלה וההודעה. אסור לו: לשנות דבר בעצמו.

import android.app.Activity;
import android.content.DialogInterface;
import java.util.List;

final class ModesUi {

    private ModesUi() { }

    /** changed — אחרי פעולה שנעשתה (המסך מרענן את מה שהוא מראה). */
    static void manage(final Activity a, final Runnable changed) {
        final List<String> all = Db.dbModes(a);
        Ui.options(a, Words.Db.MODES_MANAGE_PICK, all.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { actions(a, all.get(w), changed); }
        });
    }

    private static void actions(final Activity a, final String mode, final Runnable changed) {
        Ui.options(a, mode, new String[]{Words.Db.MODE_RENAME, Words.Db.MODE_DELETE}, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface d, int w) {
                if (w == 0) {
                    Ui.askText(a, Words.Db.MODE_RENAME, mode, Words.Db.MODE_NAME, new Ui.Text1() {
                        @Override public void ok(String raw) {
                            String name = raw.trim();
                            if (name.isEmpty() || name.equals(mode)) return;
                            run(a, Verbs.UPDATE + " " + Verbs.MODE_WORD + " \"" + mode + "\" " + Verbs.SW_NAME + "\"" + name.replace("\"", "") + "\"", changed);
                        }
                    });
                    return;
                }
                Ui.ask(a, Words.Db.MODE_DELETE, mode, Words.Db.MODE_DELETE_WHAT, Words.NO_TOUCH_FILES, Words.Db.MODE_DELETE, new Runnable() {
                    @Override public void run() { ModesUi.run(a, Words.DbCmd.N_DROP_MODE + " \"" + mode + "\"", changed); }
                });
            }
        });
    }

    /** השורה — דרך המנהל; סירוב (בתכנון) או תוצאה — בהודעה. */
    private static void run(final Activity a, String line, final Runnable changed) {
        final Library lib = Library.get(a);
        final Manager.Act act = Manager.onVerbLine(line, Paths.work(), BatchUi.vars(a, Paths.work()), lib);
        if (act.error() != null) {
            new android.app.AlertDialog.Builder(a).setMessage(act.error()).setPositiveButton(Words.OK, null).show();
            return;
        }
        final PhysicalUi.Busy busy = new PhysicalUi.Busy(a, Words.Db.MODES_MANAGE);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final String said = act.say(lib);
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        busy.close();
                        if (a.isFinishing()) return;
                        new android.app.AlertDialog.Builder(a).setMessage(said).setPositiveButton(Words.OK, null).show();
                        if (changed != null) changed.run();
                    }
                });
            }
        }).start();
    }
}
