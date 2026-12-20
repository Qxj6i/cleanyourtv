package com.gathin.tvhome;

import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import static org.junit.Assert.assertEquals;

/** Robolectric UI-level checks for D-pad navigation across visible top-bar controls. */
@RunWith(RobolectricTestRunner.class)
public class TopBarFocusGraphTest {
    private LinearLayout bar(boolean hideMiddle) {
        LinearLayout bar = new LinearLayout(RuntimeEnvironment.getApplication());
        int[] ids = {101, 102, 103, 104};
        for (int i = 0; i < ids.length; i++) {
            TextView button = new TextView(RuntimeEnvironment.getApplication());
            button.setId(ids[i]);
            button.setFocusable(true);
            if (hideMiddle && i == 1) button.setVisibility(android.view.View.GONE);
            bar.addView(button);
        }
        return bar;
    }

    @Test public void ltrMovesAcrossVisibleButtonsAndStopsAtBothEdges() {
        LinearLayout bar = bar(true);
        TopBarFocusGraph.connect(bar, false);
        assertEquals(101, bar.getChildAt(0).getNextFocusLeftId());
        assertEquals(103, bar.getChildAt(0).getNextFocusRightId());
        assertEquals(101, bar.getChildAt(2).getNextFocusLeftId());
        assertEquals(104, bar.getChildAt(2).getNextFocusRightId());
        assertEquals(103, bar.getChildAt(3).getNextFocusLeftId());
        assertEquals(104, bar.getChildAt(3).getNextFocusRightId());
    }

    @Test public void rtlReversesHorizontalNeighboursWithoutEdgeEscape() {
        LinearLayout bar = bar(false);
        TopBarFocusGraph.connect(bar, true);
        assertEquals(101, bar.getChildAt(0).getNextFocusLeftId());
        assertEquals(102, bar.getChildAt(0).getNextFocusRightId());
        assertEquals(103, bar.getChildAt(2).getNextFocusLeftId());
        assertEquals(102, bar.getChildAt(2).getNextFocusRightId());
        assertEquals(104, bar.getChildAt(3).getNextFocusLeftId());
        assertEquals(103, bar.getChildAt(3).getNextFocusRightId());
    }
}
