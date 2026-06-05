package com.example.emotionaltraveltracker.ui.map;

import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.github.chrisbanes.photoview.PhotoView;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

public class ImagePagerAdapter extends RecyclerView.Adapter<ImagePagerAdapter.ViewHolder> {

    private List<Uri> images;
    private boolean isViewer;

    public ImagePagerAdapter(List<Uri> images, boolean isViewer) {
        this.images = images;
        this.isViewer = isViewer;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        ImageView img;
        if (isViewer) {
            img = new PhotoView(parent.getContext());
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);

            img.setOnTouchListener((v, event) -> {
                if (((PhotoView) img).getScale() > 1f) {
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                } else {
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                }
                return false;
            });
        } else {
            img = new ImageView(parent.getContext());
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        }

        img.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        return new ViewHolder(img);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        ImageView imageView = (ImageView) holder.itemView;

        imageView.setTransitionName("image_transition_" + position);

        Glide.with(imageView.getContext())
                .load(images.get(position))
                .skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .into(imageView);

        if (isViewer) {
            ((PhotoView) imageView).setOnViewTapListener((view, x, y) -> {
                if (listener != null) {
                    listener.onClick(imageView, images, position);
                }
            });
        } else {
            imageView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onClick(imageView, images, position);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return images.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        public ViewHolder(View itemView) {
            super(itemView);
        }
    }
    public interface OnImageClickListener {
        void onClick(View sharedView, List<Uri> images, int position);
    }

    private OnImageClickListener listener;

    public void setOnImageClickListener(OnImageClickListener listener) {
        this.listener = listener;
    }
}
