package ies.agora.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import ies.agora.R;
import ies.agora.databinding.ItemMediaBinding;
import ies.agora.model.MediaItem;
import ies.agora.utils.SettingsManager;
import java.util.ArrayList;
import java.util.List;

public class MediaAdapter extends RecyclerView.Adapter<MediaAdapter.ViewHolder> {
    private List<MediaItem> items = new ArrayList<>();
    private final OnItemClickListener listener;
    private final OnAddPendingClickListener addListener;
    private OnMarkWatchedClickListener markWatchedListener;
    private OnDeletePendingClickListener deletePendingListener;

    public interface OnItemClickListener { void onItemClick(MediaItem item); }
    public interface OnAddPendingClickListener { void onAddClick(MediaItem item); }
    public interface OnMarkWatchedClickListener { void onMarkWatchedClick(MediaItem item); }
    public interface OnDeletePendingClickListener { void onDeleteClick(MediaItem item); }

    public MediaAdapter(OnItemClickListener listener, OnAddPendingClickListener addListener) {
        this.listener = listener;
        this.addListener = addListener;
    }

    public void setMarkWatchedListener(OnMarkWatchedClickListener markWatchedListener) {
        this.markWatchedListener = markWatchedListener;
        notifyDataSetChanged();
    }

    public void setDeletePendingListener(OnDeletePendingClickListener deletePendingListener) {
        this.deletePendingListener = deletePendingListener;
        notifyDataSetChanged();
    }

    public void setItems(List<MediaItem> newItems) {
        this.items = newItems;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMediaBinding binding = ItemMediaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MediaItem item = items.get(position);

        holder.binding.tvTitle.setText(item.getDisplayTitle());
        holder.binding.tvOverviewItem.setText(item.getOverview());

        String typeStr = "movie".equals(item.getType()) ? holder.itemView.getContext().getString(R.string.type_movie) : holder.itemView.getContext().getString(R.string.type_tv_show);

        String year = item.getYear() != null ? item.getYear() : "";
        holder.binding.tvSubtitle.setText(year + (year.isEmpty() ? "" : " • ") + typeStr);

        SettingsManager prefs = new SettingsManager(holder.itemView.getContext());
        if (prefs.shouldLoadImages() && item.getBackdropPath() != null) {
            String url = item.getBackdropPath().startsWith("http") ? item.getBackdropPath() : "https://image.tmdb.org/t/p/w500" + item.getBackdropPath();
            Glide.with(holder.itemView.getContext())
                    .load(url)
                    .into(holder.binding.ivPoster);
        } else {
            holder.binding.ivPoster.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));

        if (addListener == null) {
            holder.binding.btnAddPending.setVisibility(View.GONE);
        } else {
            holder.binding.btnAddPending.setVisibility(View.VISIBLE);
            holder.binding.btnAddPending.setOnClickListener(v -> addListener.onAddClick(item));
        }

        if (deletePendingListener != null) {
            holder.binding.btnDeletePending.setVisibility(View.VISIBLE);
            holder.binding.btnDeletePending.setOnClickListener(v -> deletePendingListener.onDeleteClick(item));
        } else {
            holder.binding.btnDeletePending.setVisibility(View.GONE);
        }

        if (markWatchedListener != null) {
            holder.binding.btnMarkWatched.setVisibility(View.VISIBLE);
            holder.binding.btnMarkWatched.setOnClickListener(v -> markWatchedListener.onMarkWatchedClick(item));
        } else {
            holder.binding.btnMarkWatched.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() { return items != null ? items.size() : 0; }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemMediaBinding binding;

        ViewHolder(ItemMediaBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}