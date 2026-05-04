package ies.agora.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import ies.agora.R;
import ies.agora.databinding.FragmentRecommendationsBinding;
import ies.agora.model.MediaItem;
import ies.agora.viewmodel.MediaViewModel;
import java.util.ArrayList;

public class RecommendationsFragment extends Fragment {
    private MediaViewModel viewModel;
    private MediaAdapter adapter;
    private FragmentRecommendationsBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentRecommendationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(MediaViewModel.class);

        binding.rvRecommendationsGrid.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new MediaAdapter(item -> {
            viewModel.selectMedia(item);
            Navigation.findNavController(view).navigate(R.id.detailFragment);
        }, null);
        binding.rvRecommendationsGrid.setAdapter(adapter);

        adapter.setItems(new ArrayList<>());

        if (getArguments() != null && getArguments().containsKey("mediaId")) {
            int mediaId = getArguments().getInt("mediaId");
            String mediaType = getArguments().getString("mediaType", "movie");
            String title = getArguments().getString("mediaTitle", "");

            binding.tvRecTitle.setText(getString(R.string.similar_to, title));
            viewModel.loadRecommendations(mediaType, mediaId);
        } else {
            binding.tvRecTitle.setText(getString(R.string.searching_tastes));

            viewModel.getFirestorePendingList().observe(getViewLifecycleOwner(), pendingList -> {
                viewModel.getFirestorePendingList().removeObservers(getViewLifecycleOwner());

                if (pendingList != null && !pendingList.isEmpty()) {
                    MediaItem lastPending = pendingList.get(0);

                    String title = lastPending.getDisplayTitle() != null ? lastPending.getDisplayTitle() : getString(R.string.your_pending_titles);
                    binding.tvRecTitle.setText(getString(R.string.because_you_want_to_watch, title));

                    String type = lastPending.getType() != null ? lastPending.getType() : "movie";
                    viewModel.loadRecommendations(type, lastPending.getId());
                } else {
                    binding.tvRecTitle.setText(getString(R.string.add_content_pending_personalized));
                }
            });
        }

        viewModel.getRecommendations().observe(getViewLifecycleOwner(), recs -> {
            if (recs != null && !recs.isEmpty()) {
                adapter.setItems(recs);
            } else if (recs != null && recs.isEmpty()) {
                binding.tvRecTitle.setText(getString(R.string.no_exact_recommendations));
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}