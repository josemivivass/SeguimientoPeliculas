package ies.agora.ui;

import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import ies.agora.databinding.ItemCommentBinding;
import ies.agora.model.Comment;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.ViewHolder> {
    private List<Comment> comments = new ArrayList<>();

    public void setComments(List<Comment> comments) {
        this.comments = comments;
        notifyDataSetChanged();
    }

    @NonNull @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCommentBinding binding = ItemCommentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Comment c = comments.get(position);
        holder.binding.tvCommentAuthor.setText(c.authorName);
        holder.binding.tvCommentText.setText(c.text);
        holder.binding.tvAvatar.setText(c.authorName != null && !c.authorName.isEmpty() ? c.authorName.substring(0, 1).toUpperCase() : "U");
        if (c.createdAt != null) {
            holder.binding.tvCommentTime.setText(DateUtils.getRelativeTimeSpanString(c.createdAt.getTime(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS));
        }
    }

    @Override
    public int getItemCount() { return comments.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemCommentBinding binding;
        ViewHolder(ItemCommentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}