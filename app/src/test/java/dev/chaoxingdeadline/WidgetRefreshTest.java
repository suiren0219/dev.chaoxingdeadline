package dev.chaoxingdeadline;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAppWidgetManager;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class WidgetRefreshTest {
    private final Context context = RuntimeEnvironment.getApplication();
    private final AppWidgetManager manager = AppWidgetManager.getInstance(context);
    private final ShadowAppWidgetManager widgets = shadowOf(manager);

    private int createList(int height) {
        int id = widgets.createWidget(DeadlineScheduleWidget.class, R.layout.widget_schedule);
        Bundle options = new Bundle();
        options.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height);
        manager.updateAppWidgetOptions(id, options);
        return id;
    }

    private DeadlineItem item(String title) {
        DeadlineItem item = new DeadlineItem();
        item.type = DeadlineStore.TYPE_HOMEWORK;
        item.title = title;
        item.course = "Math";
        item.dueAt = System.currentTimeMillis() + 3_600_000L;
        return item;
    }

    @Test
    public void noMatchingWidgetsDoNotLoadItems() {
        AtomicInteger reads = new AtomicInteger();
        DeadlineWidgetProvider.updateWidgets(context, true, () -> {
            reads.incrementAndGet();
            return Collections.emptyList();
        });
        widgets.createWidget(DeadlineWidgetCompact.class, R.layout.widget_compact);
        DeadlineWidgetProvider.updateWidgets(context, false, () -> {
            reads.incrementAndGet();
            return Collections.emptyList();
        });
        assertEquals(0, reads.get());
    }

    @Test
    public void oneSnapshotFeedsBothSizesAndEmptyRefreshReplacesIt() {
        int compact = widgets.createWidget(DeadlineWidgetCompact.class, R.layout.widget_compact);
        int shortId = createList(120);
        int tallId = createList(320);
        List<DeadlineItem> items = List.of(item("A"), item("B"), item("C"));
        AtomicInteger reads = new AtomicInteger();
        DeadlineWidgetProvider.updateWidgets(context, true, () -> {
            reads.incrementAndGet();
            return items;
        });
        assertEquals(1, reads.get());
        TextView count = widgets.getViewFor(compact).findViewById(R.id.w_count);
        assertEquals("3", count.getText().toString());
        ViewGroup shortRows = widgets.getViewFor(shortId).findViewById(R.id.s_rows);
        ViewGroup tallRows = widgets.getViewFor(tallId).findViewById(R.id.s_rows);
        assertEquals(1, shortRows.getChildCount());
        assertEquals(3, tallRows.getChildCount());
        TextView title = tallRows.getChildAt(2).findViewById(R.id.r_title);
        assertEquals("C", title.getText().toString());

        DeadlineWidgetProvider.updateWidgets(context, false, () -> {
            reads.incrementAndGet();
            return Collections.emptyList();
        });
        assertEquals(2, reads.get());
        for (int id : new int[]{shortId, tallId}) {
            View view = widgets.getViewFor(id);
            assertEquals(View.VISIBLE, view.findViewById(R.id.s_todo_empty).getVisibility());
            assertEquals(View.GONE, view.findViewById(R.id.s_rows).getVisibility());
        }
        assertEquals("3", ((TextView) widgets.getViewFor(compact).findViewById(R.id.w_count)).getText().toString());
    }
}
