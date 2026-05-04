package ies.agora.ui;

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
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import ies.agora.R;
import ies.agora.api.RetrofitClient;
import ies.agora.databinding.FragmentSettingsBinding;
import ies.agora.ui.auth.AuthActivity;
import ies.agora.utils.SettingsManager;
import ies.agora.viewmodel.MediaViewModel;

public class SettingsFragment extends Fragment {
    private SettingsManager prefs;
    private MediaViewModel viewModel;
    private FragmentSettingsBinding binding;
    private final String[] langCodes = {"es-ES", "en-US", "fr-FR", "de-DE"};
    private final String[] langNames = {"Español (España)", "Inglés (EEUU)", "Francés", "Alemán"};
    private FirebaseFirestore db;
    private String uid;

    private static final String SUPABASE_URL = "https://kfpforxhlzoivvrecbv.supabase.co";
    private static final String SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImtmcGZvcnhoeGx6b2l2dnJlY2J2Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzM5MTM2NjEsImV4cCI6MjA4OTQ4OTY2MX0.8cVEuuxOGv3fQC6mq73ojNtR5FMXa2yRK4j1JEJKdOw";

    private final ActivityResultLauncher<String[]> mGetContent = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    requireActivity().getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    uploadImageToSupabase(uri);
                }
            }
    );

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        prefs = new SettingsManager(requireContext());
        viewModel = new ViewModelProvider(requireActivity()).get(MediaViewModel.class);

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";

        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), R.layout.item_spinner, langNames);
        adapter.setDropDownViewResource(R.layout.item_spinner);
        binding.spinnerLang.setAdapter(adapter);

        loadCurrentSettings();

        if (!uid.isEmpty()) {
            db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    if (doc.getString("displayName") != null) {
                        binding.etUserName.setText(doc.getString("displayName"));
                    }
                    if (doc.contains("photoUrl") && doc.getString("photoUrl") != null) {
                        Glide.with(this).load(doc.getString("photoUrl")).circleCrop().into(binding.ivProfilePhoto);
                    }
                }
            });
        }

        binding.ivProfilePhoto.setOnClickListener(v -> mGetContent.launch(new String[]{"image/*"}));

        binding.btnSaveSettings.setOnClickListener(v -> {
            String newName = binding.etUserName.getText().toString().trim();
            if (!uid.isEmpty()) {
                Map<String, Object> userUpdates = new HashMap<>();
                userUpdates.put("displayName", newName);
                db.collection("users").document(uid).set(userUpdates, SetOptions.merge());
            }

            prefs.saveWifiOnly(binding.switchWifi.isChecked());
            String selectedLang = langCodes[binding.spinnerLang.getSelectedItemPosition()];
            prefs.saveLanguage(selectedLang);
            int theme = binding.rgTheme.getCheckedRadioButtonId() == R.id.rbDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
            prefs.saveTheme(theme);

            viewModel.clearMediaList();
            viewModel.clearRecommendations();
            viewModel.clearPendingAndTracking();

            Toast.makeText(getContext(), getString(R.string.settings_saved), Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigateUp();

            AppCompatDelegate.setDefaultNightMode(theme);
            RetrofitClient.setLanguage(selectedLang);
            LocaleListCompat appLocale = LocaleListCompat.forLanguageTags(selectedLang);
            AppCompatDelegate.setApplicationLocales(appLocale);
        });

        binding.btnResetSettings.setOnClickListener(v -> {
            prefs.resetAll();
            loadCurrentSettings();
            viewModel.clearMediaList();
            viewModel.clearRecommendations();
            viewModel.clearPendingAndTracking();
            Toast.makeText(getContext(), getString(R.string.settings_reset), Toast.LENGTH_SHORT).show();
            Navigation.findNavController(v).navigateUp();
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            RetrofitClient.setLanguage("es-ES");
            LocaleListCompat appLocale = LocaleListCompat.forLanguageTags("es-ES");
            AppCompatDelegate.setApplicationLocales(appLocale);
        });

        binding.btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(requireActivity(), AuthActivity.class);
            startActivity(intent);
            requireActivity().finish();
        });
    }

    private void uploadImageToSupabase(Uri imageUri) {
        if(uid.isEmpty()) return;
        Toast.makeText(getContext(), getString(R.string.uploading_photo), Toast.LENGTH_SHORT).show();

        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                InputStream is = requireActivity().getContentResolver().openInputStream(imageUri);
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                int nRead;
                byte[] data = new byte[16384];
                while ((nRead = is.read(data, 0, data.length)) != -1) {
                    buffer.write(data, 0, nRead);
                }
                byte[] bytes = buffer.toByteArray();
                is.close();

                OkHttpClient client = new OkHttpClient();
                String mimeType = requireActivity().getContentResolver().getType(imageUri);
                if (mimeType == null) mimeType = "image/jpeg";
                RequestBody body = RequestBody.create(MediaType.parse(mimeType), bytes);

                String filename = uid + "_" + System.currentTimeMillis() + ".jpg";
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
                    requireActivity().runOnUiThread(() -> {
                        db.collection("users").document(uid).update("photoUrl", publicUrl);
                        Glide.with(this).load(publicUrl).circleCrop().into(binding.ivProfilePhoto);
                        Toast.makeText(getContext(), getString(R.string.photo_updated), Toast.LENGTH_SHORT).show();
                    });
                } else {
                    String err = response.body() != null ? response.body().string() : "Error desconocido";
                    Log.e("SUPABASE_ERROR", "Código: " + response.code() + " Detalles: " + err);
                    requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), getString(R.string.error_uploading), Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                Log.e("SUPABASE_ERROR", "Excepción: " + e.getMessage());
                requireActivity().runOnUiThread(() -> Toast.makeText(getContext(), getString(R.string.error_uploading), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void loadCurrentSettings() {
        binding.switchWifi.setChecked(prefs.isWifiOnly());
        if (prefs.getTheme() == AppCompatDelegate.MODE_NIGHT_YES) binding.rbDark.setChecked(true);
        else binding.rbLight.setChecked(true);
        String currentLang = prefs.getLanguage();
        for (int i = 0; i < langCodes.length; i++) {
            if (langCodes[i].equals(currentLang)) {
                binding.spinnerLang.setSelection(i);
                break;
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}