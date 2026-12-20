package com.gathin.tvhome;

import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

/** Deterministic horizontal D-pad focus graph for the launcher top bar. */
final class TopBarFocusGraph {
    private TopBarFocusGraph() { }

    static void connect(ViewGroup container, boolean rtl) {
        if (container == null) return;
        List<View> visible = new ArrayList<>();
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            if (child.getVisibility() == View.VISIBLE && child.isFocusable() && child.getId() != View.NO_ID) {
                visible.add(child);
            }
        }
        for (int i = 0; i < visible.size(); i++) {
            View child = visible.get(i);
            int left = rtl ? (i + 1 < visible.size() ? visible.get(i + 1).getId() : child.getId())
                    : (i > 0 ? visible.get(i - 1).getId() : child.getId());
            int right = rtl ? (i > 0 ? visible.get(i - 1).getId() : child.getId())
                    : (i + 1 < visible.size() ? visible.get(i + 1).getId() : child.getId());
            child.setNextFocusLeftId(left);
            child.setNextFocusRightId(right);
        }
    }
}
