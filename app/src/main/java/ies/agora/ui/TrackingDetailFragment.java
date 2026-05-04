package ies.agora.ui;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import ies.agora.R;
import ies.agora.databinding.FragmentTrackingDetailBinding;
import ies.agora.viewmodel.MediaViewModel;

public class TrackingDetailFragment extends Fragment {
    private FragmentTrackingDetailBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTrackingDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        MediaViewModel viewModel = new ViewModelProvider(requireActivity()).get(MediaViewModel.class);

        viewModel.getSelectedTracking().observe(getViewLifecycleOwner(), track -> {
            if (track != null) {
                String dateStr = track.dateWatched != null ? track.dateWatched : "";
                binding.tvTrackDetailDate.setText(getString(R.string.watched_on) + " " + dateStr);
                binding.trackDetailRating.setRating(track.rating);

                if (track.backdropPath != null && !track.backdropPath.isEmpty()) {
                    String url = track.backdropPath.startsWith("http") ? track.backdropPath : "https://image.tmdb.org/t/p/w500" + track.backdropPath;
                    Glide.with(this).load(url).into(binding.ivTrackDetailPoster);
                }

                if (track.imageUri != null && !track.imageUri.isEmpty()) {
                    Glide.with(this)
                            .load(track.imageUri)
                            .error(Glide.with(this).load(track.backdropPath))
                            .into(binding.ivTrackDetailUserImage);
                    binding.ivTrackDetailUserImage.setVisibility(View.VISIBLE);
                } else {
                    binding.ivTrackDetailUserImage.setVisibility(View.GONE);
                }

                viewModel.getFilteredTrackingList(null, "all", null, null, null, "createdAt", true).observe(getViewLifecycleOwner(), list -> {
                    if (list != null) {
                        for (ies.agora.db.TrackingEntity updatedTrack : list) {
                            if (updatedTrack != null && updatedTrack.id == track.id) {
                                String title = updatedTrack.title != null ? updatedTrack.title : getString(R.string.unknown_title);
                                binding.tvTrackDetailTitle.setText(title);

                                String safeType = updatedTrack.type != null ? updatedTrack.type : "";
                                binding.tvTrackDetailType.setText("movie".equals(safeType) ? getString(R.string.type_movie) : getString(R.string.type_tv_show));
                                break;
                            }
                        }
                    }
                });
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}