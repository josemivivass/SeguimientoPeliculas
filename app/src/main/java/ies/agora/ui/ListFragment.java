package ies.agora.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.google.android.material.tabs.TabLayout;
import ies.agora.R;
import ies.agora.databinding.FragmentListBinding;
import ies.agora.model.MediaItem;
import ies.agora.utils.SettingsManager;
import ies.agora.viewmodel.MediaViewModel;
import java.util.List;
import java.util.Random;

public class ListFragment extends Fragment {
    private MediaViewModel viewModel;
    private MediaAdapter adapter;
    private FragmentListBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(MediaViewModel.class);

        if (!viewModel.isWelcomeShown()) {
            viewModel.setWelcomeShown(true);
            SettingsManager prefs = new SettingsManager(requireContext());
            String userName = prefs.getName();

            if (userName.isEmpty()) {
                new AlertDialog.Builder(requireContext())
                        .setTitle(getString(R.string.dialog_welcome_title))
                        .setMessage(getString(R.string.dialog_welcome_msg))
                        .setPositiveButton(getString(R.string.go_to_settings), (dialog, which) -> Navigation.findNavController(view).navigate(R.id.action_listFragment_to_settingsFragment))
                        .setNegativeButton(getString(R.string.later), null)
                        .show();
            } else {
                viewModel.getFirestorePendingList().observe(getViewLifecycleOwner(), new androidx.lifecycle.Observer<List<MediaItem>>() {
                    @Override
                    public void onChanged(List<MediaItem> pendingEntities) {
                        viewModel.getFirestorePendingList().removeObserver(this);
                        if (pendingEntities != null && !pendingEntities.isEmpty()) {
                            MediaItem randomPending = pendingEntities.get(new Random().nextInt(pendingEntities.size()));

                            new AlertDialog.Builder(requireContext())
                                    .setTitle(getString(R.string.hello_user, userName))
                                    .setMessage(getString(R.string.pending_reminder, randomPending.getDisplayTitle()))
                                    .setPositiveButton(getString(R.string.go_to_tracking), (dialog, which) -> {
                                        Bundle bundle = new Bundle();
                                        bundle.putString("preloadTitle", randomPending.getDisplayTitle());
                                        bundle.putString("preloadType", randomPending.getType());
                                        Navigation.findNavController(view).navigate(R.id.action_listFragment_to_addTrackingFragment, bundle);
                                    })
                                    .setNegativeButton(getString(R.string.not_seen_yet), null)
                                    .show();
                        }
                    }
                });
            }
        }

        adapter = new MediaAdapter(
                item -> {
                    viewModel.selectMedia(item);
                    Navigation.findNavController(view).navigate(R.id.action_listFragment_to_detailFragment);
                },
                item -> {
                    viewModel.saveToPendingFirestore(item);
                    Toast.makeText(getContext(), getString(R.string.saved_to_pending), Toast.LENGTH_SHORT).show();
                }
        );
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerView.setAdapter(adapter);

        if ("tv".equals(viewModel.getCurrentType())) {
            TabLayout.Tab tab = binding.tabLayout.getTabAt(1);
            if (tab != null) tab.select();
        } else {
            TabLayout.Tab tab = binding.tabLayout.getTabAt(0);
            if (tab != null) tab.select();
        }

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                String type = tab.getPosition() == 0 ? "movie" : "tv";
                if (!type.equals(viewModel.getCurrentType()) || viewModel.getMediaList().getValue() == null || viewModel.getMediaList().getValue().isEmpty()) {
                    viewModel.loadMedia(type, false);
                }
            }
            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}
            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        binding.swipeRefresh.setOnRefreshListener(() -> {
            viewModel.loadMedia(viewModel.getCurrentType(), true);
            binding.swipeRefresh.setRefreshing(false);
        });

        viewModel.getMediaList().observe(getViewLifecycleOwner(), items -> adapter.setItems(items));
        viewModel.getError().observe(getViewLifecycleOwner(), err -> {
            if(err != null) Toast.makeText(getContext(), err, Toast.LENGTH_SHORT).show();
        });

        if (viewModel.getMediaList().getValue() == null || viewModel.getMediaList().getValue().isEmpty()) {
            viewModel.loadMedia(viewModel.getCurrentType(), false);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}