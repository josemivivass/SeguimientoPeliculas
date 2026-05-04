package ies.agora.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import ies.agora.R;
import ies.agora.databinding.ItemTrackingBinding;
import ies.agora.db.TrackingEntity;
import java.util.ArrayList;
import java.util.List;

public class TrackingAdapter extends RecyclerView.Adapter<TrackingAdapter.ViewHolder> {
    private List<TrackingEntity> items = new ArrayList<>();
    private final OnItemClickListener listener;

    public interface OnItemClickListener { void onItemClick(TrackingEntity item); }

    public TrackingAdapter(OnItemClickListener listener) { this.listener = listener; }

    public void setItems(List<TrackingEntity> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTrackingBinding binding = ItemTrackingBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TrackingEntity item = items.get(position);
        holder.binding.tvTrackTitle.setText(item.title);

        String typeStr = "movie".equals(item.type) ? holder.itemView.getContext().getString(R.string.type_movie) : holder.itemView.getContext().getString(R.string.type_tv_show);
        holder.binding.tvTrackDate.setText(item.dateWatched + " • " + typeStr);

        if (item.imageUri != null && !item.imageUri.isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(item.imageUri)
                    .error(Glide.with(holder.itemView.getContext()).load(item.backdropPath))
                    .into(holder.binding.ivTrackPoster);
        } else {
            Glide.with(holder.itemView.getContext())
                    .load(item.backdropPath)
                    .into(holder.binding.ivTrackPoster);
        }

        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemTrackingBinding binding;
        ViewHolder(ItemTrackingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}