package ies.agora.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.Executors;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import ies.agora.R;
import ies.agora.databinding.FragmentAddTrackingBinding;
import ies.agora.db.TrackingEntity;
import ies.agora.model.MediaItem;
import ies.agora.viewmodel.MediaViewModel;

public class AddTrackingFragment extends Fragment {
    private Uri selectedImageUri = null;
    private List<MediaItem> currentResults = new ArrayList<>();
    private MediaItem preloadedItem = null;
    private FragmentAddTrackingBinding binding;
    private MediaViewModel viewModel;

    private static final String SUPABASE_URL = "https://kfpforxhlzoivvrecbv.supabase.co";
    private static final String SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImtmcGZvcnhoeGx6b2l2dnJlY2J2Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzM5MTM2NjEsImV4cCI6MjA4OTQ4OTY2MX0.8cVEuuxOGv3fQC6mq73ojNtR5FMXa2yRK4j1JEJKdOw";

    private final ActivityResultLauncher<String[]> mGetContent = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    requireActivity().getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    selectedImageUri = uri;
                    binding.ivPreview.setImageURI(uri);
                }
            }
    );

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentAddTrackingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(MediaViewModel.class);

        binding.btnSearch.setOnClickListener(v -> {
            preloadedItem = null;
            String type = binding.rgType.getCheckedRadioButtonId() == R.id.rbMovie ? "movie" : "tv";
            viewModel.searchMedia(type, binding.etSearchQuery.getText().toString());
        });

        viewModel.getSearchResults().observe(getViewLifecycleOwner(), items -> {
            currentResults = items;
            List<String> titles = new ArrayList<>();
            for (MediaItem m : items) titles.add(m.getDisplayTitle());
            binding.spinnerResults.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, titles));
        });

        binding.tvDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(getContext(), (picker, y, m, d) -> binding.tvDate.setText(d + "/" + (m+1) + "/" + y),
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        binding.btnUploadImage.setOnClickListener(v -> mGetContent.launch(new String[]{"image/*"}));

        binding.btnSaveTracking.setOnClickListener(v -> {
            if (binding.tvDate.getText().toString().equals(getString(R.string.date_placeholder))) {
                Toast.makeText(getContext(), getString(R.string.fill_title_date), Toast.LENGTH_SHORT).show();
                return;
            }

            MediaItem selected;
            if (preloadedItem != null) {
                selected = preloadedItem;
            } else {
                if (currentResults.isEmpty() || binding.spinnerResults.getSelectedItemPosition() < 0) {
                    Toast.makeText(getContext(), getString(R.string.fill_title_date), Toast.LENGTH_SHORT).show();
                    return;
                }
                selected = currentResults.get(binding.spinnerResults.getSelectedItemPosition());
            }

            binding.btnSaveTracking.setEnabled(false);
            Toast.makeText(getContext(), "Guardando seguimiento...", Toast.LENGTH_SHORT).show();

            if (selectedImageUri != null) {
                uploadImageToSupabase(selected, binding.tvDate.getText().toString(), binding.ratingBar.getRating());
            } else {
                saveTracking(selected, binding.tvDate.getText().toString(), binding.ratingBar.getRating(), null);
            }
        });

        if (getArguments() != null) {
            String pTitle = getArguments().getString("preloadTitle", "");
            String pType = getArguments().getString("preloadType", "");
            int pId = getArguments().getInt("preloadId", -1);
            String pBackdrop = getArguments().getString("preloadBackdrop", "");
            boolean pTodayDate = getArguments().getBoolean("preloadTodayDate", false);

            if (!pTitle.isEmpty()) {
                binding.etSearchQuery.setText(pTitle);
                if ("movie".equals(pType)) binding.rgType.check(R.id.rbMovie);
                else if ("tv".equals(pType)) binding.rgType.check(R.id.rbTv);

                if (pId != -1) {
                    preloadedItem = new MediaItem();
                    preloadedItem.setId(pId);
                    preloadedItem.setTitle(pTitle);
                    preloadedItem.setType(pType);
                    preloadedItem.setBackdropPath(pBackdrop);
                } else {
                    viewModel.searchMedia(pType, pTitle);
                }
            }

            if (pTodayDate) {
                Calendar cal = Calendar.getInstance();
                String today = cal.get(Calendar.DAY_OF_MONTH) + "/" + (cal.get(Calendar.MONTH) + 1) + "/" + cal.get(Calendar.YEAR);
                binding.tvDate.setText(today);
            }
        }
    }

    private void uploadImageToSupabase(MediaItem selected, String date, float rating) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                InputStream is = requireActivity().getContentResolver().openInputStream(selectedImageUri);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                int nRead;
                byte[] data = new byte[16384];
                while ((nRead = is.read(data, 0, data.length)) != -1) {
                    buffer.write(data, 0, nRead);
                }
                byte[] bytes = buffer.toByteArray();
                is.close();

                OkHttpClient client = new OkHttpClient();
                String mimeType = requireActivity().getContentResolver().getType(selectedImageUri);
                if (mimeType == null) mimeType = "image/jpeg";
                RequestBody body = RequestBody.create(MediaType.parse(mimeType), bytes);

                String filename = "track_" + selected.getId() + "_" + System.currentTimeMillis() + ".jpg";
                String url = SUPABASE_URL + "/storage/v1/object/avatars/" + filename;

                Request request = new Request.Builder()
                        .url(url)
                        .post(body)
                        .addHeader("Authorization", "Bearer " + SUPABASE_KEY)
                        .addHeader("apikey", SUPABASE_KEY)
                        .build();

                Response response = client.newCall(request).execute();
                if (response.isSuccessful()) {
                    String publicUrl = SUPABASE_URL + "/storage/v1/object/public/avatars/" + filename;
                    requireActivity().runOnUiThread(() -> saveTracking(selected, date, rating, publicUrl));
                } else {
                    String err = response.body() != null ? response.body().string() : "Error desconocido";
                    Log.e("SUPABASE_ERROR", "Código: " + response.code() + " Detalles: " + err);
                    requireActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), getString(R.string.error_uploading), Toast.LENGTH_SHORT).show();
                        binding.btnSaveTracking.setEnabled(true);
                    });
                }
            } catch (Exception e) {
                Log.e("SUPABASE_ERROR", "Excepción: " + e.getMessage());
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), getString(R.string.error_uploading), Toast.LENGTH_SHORT).show();
                    binding.btnSaveTracking.setEnabled(true);
                });
            }
        });
    }

    private void saveTracking(MediaItem selected, String date, float rating, String imageUrl) {
        TrackingEntity track = new TrackingEntity();
        track.id = selected.getId();
        track.title = selected.getDisplayTitle();
        track.type = selected.getType();
        track.backdropPath = selected.getBackdropPath();
        track.dateWatched = date;
        track.rating = rating;
        track.imageUri = imageUrl;

        viewModel.saveToTracking(track);
        viewModel.removeFromPendingFirestore(selected);

        Toast.makeText(getContext(), getString(R.string.saved_successfully), Toast.LENGTH_SHORT).show();
        Navigation.findNavController(requireView()).navigateUp();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}