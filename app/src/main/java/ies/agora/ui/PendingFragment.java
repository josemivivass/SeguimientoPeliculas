package ies.agora.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import ies.agora.R;
import ies.agora.databinding.FragmentPendingBinding;
import ies.agora.viewmodel.MediaViewModel;

public class PendingFragment extends Fragment {

    private MediaViewModel viewModel;
    private MediaAdapter adapter;
    private FragmentPendingBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentPendingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MediaViewModel.class);

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new MediaAdapter(
                item -> {
                    viewModel.selectMedia(item);
                    Navigation.findNavController(view).navigate(R.id.detailFragment);
                },
                null
        );

        adapter.setMarkWatchedListener(item -> {
            Bundle bundle = new Bundle();
            bundle.putString("preloadTitle", item.getDisplayTitle());
            bundle.putString("preloadType", item.getType());
            bundle.putInt("preloadId", item.getId());
            if (item.getBackdropPath() != null) {
                bundle.putString("preloadBackdrop", item.getBackdropPath());
            }
            bundle.putBoolean("preloadTodayDate", true);
            Navigation.findNavController(view).navigate(R.id.addTrackingFragment, bundle);
        });

        adapter.setDeletePendingListener(item -> {
            viewModel.removeFromPendingFirestore(item);
            Toast.makeText(getContext(), getString(R.string.removed_from_pending), Toast.LENGTH_SHORT).show();
        });

        binding.recyclerView.setAdapter(adapter);

        viewModel.getFirestorePendingList().observe(getViewLifecycleOwner(), items -> {
            if (items != null) {
                adapter.setItems(items);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}