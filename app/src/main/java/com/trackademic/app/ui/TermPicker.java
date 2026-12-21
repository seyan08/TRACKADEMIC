package com.trackademic.app.ui;

import android.content.Context;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.function.Consumer;

import com.trackademic.app.model.Term;

/** A dialog that lets the student choose a term, for example "2nd Year · 1st Sem". */
public final class TermPicker {
    private TermPicker() { }

    public static void show(Context context, int current, Consumer<Integer> onPicked) {
        List<Integer> terms = Term.all();
        String[] names = new String[terms.size() + 1];
        int[] codes = new int[terms.size() + 1];
        names[0] = Term.label(Term.NONE);
        codes[0] = Term.NONE;
        int checked = 0;
        for (int i = 0; i < terms.size(); i++) {
            names[i + 1] = Term.label(terms.get(i));
            codes[i + 1] = terms.get(i);
            if (terms.get(i) == current) checked = i + 1;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle("Choose a term")
                .setSingleChoiceItems(names, checked, (dialog, which) -> {
                    onPicked.accept(codes[which]);
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}