package pl.desmoxan.kalendarz;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.graphics.Paint;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Lista tabletek jednego dnia z przyciskami: Wzięta / Na koniec dnia / Cofnij i zmiana godziny. */
final class DoseViews {

    private DoseViews() {
    }

    static void addDoseRows(Activity a, Plan plan, int dayIdx, LinearLayout into, Runnable onChange) {
        Plan.Day day = plan.getDay(dayIdx);
        for (Plan.Dose x : day.sorted()) {
            LinearLayout row = Ui.vbox(a);
            row.setBackground(Ui.rounded(a, Ui.WHITE, Ui.LIGHT_GREY));
            int p = Ui.dp(a, 10);
            row.setPadding(p, p, p, p);

            LinearLayout line = Ui.hbox(a);
            TextView time = Ui.text(a, Plan.hm(x.m), 22, Ui.TEXT, true);
            if (x.s == Plan.MOVED) {
                time.setPaintFlags(time.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                time.setTextColor(Ui.GREY);
            }
            if (x.s == Plan.PLANNED) {
                time.setTextColor(Ui.DARK_BLUE);
                time.setOnClickListener(v -> editTime(a, plan, dayIdx, x, onChange));
            }
            line.addView(time);

            String label;
            int color;
            if (x.s == Plan.TAKEN) {
                label = "✓ wzięta";
                color = Ui.GREEN;
            } else if (x.s == Plan.MOVED) {
                Plan.Dose child = null;
                for (Plan.Dose o : day.doses) if (o.extra && o.from == x.id) child = o;
                label = child == null ? "pominięta" : "przesunięta na " + Plan.hmShort(child.m);
                color = Ui.GREY;
            } else if (plan.isOverdue(dayIdx, x)) {
                label = "zaległa!";
                color = Ui.ORANGE;
            } else {
                label = "zaplanowana";
                color = Ui.GREY;
            }
            if (x.extra) label += " · dodana na koniec dnia";
            TextView st = Ui.text(a, label, 14, color, x.s == Plan.TAKEN);
            Ui.addWeighted(line, st, 1f, 12);
            row.addView(line);

            LinearLayout buttons = Ui.hbox(a);
            if (x.s == Plan.PLANNED) {
                Button take = Ui.button(a, "✓ Wzięta", Ui.GREEN);
                take.setOnClickListener(v -> {
                    plan.take(dayIdx, x.id);
                    AlarmScheduler.afterAction(a);
                    onChange.run();
                });
                Button move = Ui.button(a, "Na koniec dnia", Ui.GREY);
                move.setOnClickListener(v -> confirmMove(a, plan, dayIdx, x, onChange));
                Ui.addWeighted(buttons, take, 1f, 0);
                Ui.addWeighted(buttons, move, 1f, 8);
            } else {
                Button undo = Ui.button(a, "Cofnij", Ui.LIGHT_GREY);
                undo.setTextColor(Ui.TEXT);
                undo.setOnClickListener(v -> {
                    if (!plan.undo(dayIdx, x.id)) {
                        Toast.makeText(a, "Najpierw cofnij dawkę dodaną na koniec dnia.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    AlarmScheduler.reschedule(a);
                    onChange.run();
                });
                Ui.addWeighted(buttons, undo, 1f, 0);
            }
            Ui.add(row, buttons, 6);
            Ui.add(into, row, 8);
        }
    }

    private static void confirmMove(Activity a, Plan plan, int dayIdx, Plan.Dose x, Runnable onChange) {
        int nm = plan.previewMoveTime(dayIdx, x.id);
        new AlertDialog.Builder(a)
                .setTitle("Przesunąć na koniec dnia?")
                .setMessage("Tabletka z " + Plan.hm(x.m) + " zostanie pominięta, a nowa dodana na "
                        + Plan.hm(nm) + " (" + Plan.duration(plan.getShiftMinutes()) + " po ostatniej).")
                .setPositiveButton("Przesuń", (d, w) -> {
                    plan.moveToEnd(dayIdx, x.id);
                    AlarmScheduler.afterAction(a);
                    onChange.run();
                })
                .setNegativeButton("Anuluj", null)
                .show();
    }

    private static void editTime(Activity a, Plan plan, int dayIdx, Plan.Dose x, Runnable onChange) {
        int cur = ((x.m % 1440) + 1440) % 1440;
        new TimePickerDialog(a, (view, h, min) -> {
            int nm = h * 60 + min;
            if (x.m >= 1440 && nm < 12 * 60) nm += 1440; // dawka po polnocy zostaje po polnocy
            final int newM = nm;
            int n = Plan.COUNTS[dayIdx];
            if (x.extra) {
                plan.setDoseTime(dayIdx, x.id, newM);
                AlarmScheduler.reschedule(a);
                onChange.run();
                return;
            }
            String[] opts = {
                    "Tylko ten dzień",
                    "Wszystkie dni z " + Plan.tablets(n)
            };
            new AlertDialog.Builder(a)
                    .setTitle("Zmień " + Plan.hmShort(x.m) + " → " + Plan.hmShort(newM))
                    .setItems(opts, (d, which) -> {
                        plan.setDoseTime(dayIdx, x.id, newM);
                        if (which == 1) plan.applyTimeToAll(n, x.id, newM);
                        AlarmScheduler.reschedule(a);
                        onChange.run();
                        Toast.makeText(a, which == 1
                                ? "Zmieniono dla wszystkich dni z " + Plan.tablets(n)
                                : "Zmieniono dla tego dnia", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Anuluj", null)
                    .show();
        }, cur / 60, cur % 60, true).show();
    }
}
