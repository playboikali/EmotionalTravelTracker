package com.example.emotionaltraveltracker.ui.list;

import android.graphics.Canvas;
import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

public class StickyHeaderDecoration extends RecyclerView.ItemDecoration {

    @Override
    public void onDrawOver(Canvas canvas, RecyclerView parent, RecyclerView.State state) {

        View child = parent.getChildAt(0);
        if (child == null) return;

        int position = parent.getChildAdapterPosition(child);
        if(position == RecyclerView.NO_POSITION) return;

        RecyclerView.Adapter adapter = parent.getAdapter();
        if (!(adapter instanceof PlaceAdapter)) return;

        PlaceAdapter placeAdapter = (PlaceAdapter) adapter;

        while (position >= 0 && placeAdapter.getItemViewType(position) != 0) {
            position--;
        }

        if (position < 0) return;

        RecyclerView.ViewHolder holder =
                adapter.createViewHolder(parent,
                        placeAdapter.getItemViewType(position));

        adapter.bindViewHolder(holder, position);

        View header = holder.itemView;

        header.measure(
                View.MeasureSpec.makeMeasureSpec(parent.getWidth(), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(parent.getHeight(), View.MeasureSpec.UNSPECIFIED));

        header.layout(0,0,
                header.getMeasuredWidth(),
                header.getMeasuredHeight());

        canvas.save();
        canvas.translate(0, 0);
        header.draw(canvas);
        canvas.restore();
    }
}
