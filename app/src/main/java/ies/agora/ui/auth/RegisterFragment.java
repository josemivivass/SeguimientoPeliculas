package ies.agora.ui.auth;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import com.bumptech.glide.Glide;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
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
import ies.agora.MainActivity;
import ies.agora.R;
import ies.agora.databinding.FragmentRegisterBinding;

public class RegisterFragment extends Fragment {
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private GoogleSignInClient mGoogleSignInClient;
    private FragmentRegisterBinding binding;
    private Uri selectedImageUri = null;

    private static final String SUPABASE_URL = "https://kfpforxhlzoivvrecbv.supabase.co";
    private static final String SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImtmcGZvcnhoeGx6b2l2dnJlY2J2Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzM5MTM2NjEsImV4cCI6MjA4OTQ4OTY2MX0.8cVEuuxOGv3fQC6mq73ojNtR5FMXa2yRK4j1JEJKdOw";

    private final ActivityResultLauncher<String[]> mGetContent = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    requireActivity().getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    selectedImageUri = uri;
                    Glide.with(this).load(uri).circleCrop().into(binding.ivRegProfile);
                }
            }
    );

    private final ActivityResultLauncher<Intent> googleSignInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK && result.getData() != null) {
                    Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                    try {
                        GoogleSignInAccount account = task.getResult(ApiException.class);
                        firebaseAuthWithGoogle(account);
                    } catch (ApiException e) {
                        Toast.makeText(getContext(), "Fallo al registrarse con Google", Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(requireActivity(), gso);

        binding.ivRegProfile.setOnClickListener(v -> mGetContent.launch(new String[]{"image/*"}));

        binding.btnRegister.setOnClickListener(v -> {
            String name = binding.etRegName.getText().toString().trim();
            String email = binding.etRegEmail.getText().toString().trim();
            String pass = binding.etRegPass.getText().toString();
            String passConfirm = binding.etRegPassConfirm.getText().toString();

            if (name.isEmpty()) { binding.etRegName.setError("Campo requerido"); return; }
            if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]+$")) { binding.etRegEmail.setError("Formato inválido"); return; }
            if (!pass.matches("^(?=.*[A-Za-z])(?=.*\\d).{8,}$")) { binding.etRegPass.setError("Mínimo 8 caracteres, 1 letra y 1 número"); return; }
            if (!pass.equals(passConfirm)) { binding.etRegPassConfirm.setError("No coinciden"); return; }

            Toast.makeText(getContext(), "Creando cuenta...", Toast.LENGTH_SHORT).show();
            mAuth.createUserWithEmailAndPassword(email, pass).addOnCompleteListener(task -> {
                if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                    String uid = mAuth.getCurrentUser().getUid();
                    if (selectedImageUri != null) {
                        uploadImageToSupabaseAndSave(uid, name, email, selectedImageUri);
                    } else {
                        saveUserToFirestore(uid, name, email, null);
                    }
                } else {
                    Toast.makeText(getContext(), "Error al registrar", Toast.LENGTH_SHORT).show();
                }
            });
        });

        binding.btnGoogleRegister.setOnClickListener(v -> googleSignInLauncher.launch(mGoogleSignInClient.getSignInIntent()));
        binding.tvGoToLogin.setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
    }

    private void uploadImageToSupabaseAndSave(String uid, String name, String email, Uri imageUri) {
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
                    requireActivity().runOnUiThread(() -> saveUserToFirestore(uid, name, email, publicUrl));
                } else {
                    String err = response.body() != null ? response.body().string() : "Error desconocido";
                    Log.e("SUPABASE_ERROR", "Código: " + response.code() + " Detalles: " + err);
                    requireActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Error subiendo imagen a Supabase", Toast.LENGTH_SHORT).show();
                        saveUserToFirestore(uid, name, email, null);
                    });
                }
            } catch (Exception e) {
                Log.e("SUPABASE_ERROR", "Excepción: " + e.getMessage());
                requireActivity().runOnUiThread(() -> saveUserToFirestore(uid, name, email, null));
            }
        });
    }

    private void firebaseAuthWithGoogle(GoogleSignInAccount account) {
        AuthCredential credential = GoogleAuthProvider.getCredential(account.getIdToken(), null);
        mAuth.signInWithCredential(credential).addOnCompleteListener(requireActivity(), task -> {
            if (task.isSuccessful() && mAuth.getCurrentUser() != null) {
                FirebaseUser user = mAuth.getCurrentUser();
                db.collection("users").document(user.getUid()).get().addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        String photoUrl = account.getPhotoUrl() != null ? account.getPhotoUrl().toString() : null;
                        saveUserToFirestore(user.getUid(), account.getDisplayName(), user.getEmail(), photoUrl);
                    } else {
                        navigateToMain();
                    }
                });
            } else {
                Toast.makeText(getContext(), "Error autenticando", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveUserToFirestore(String uid, String name, String email, String photoUrl) {
        Map<String, Object> user = new HashMap<>();
        user.put("displayName", name);
        user.put("email", email);
        if (photoUrl != null) user.put("photoUrl", photoUrl);
        user.put("createdAt", FieldValue.serverTimestamp());
        db.collection("users").document(uid).set(user).addOnCompleteListener(t -> navigateToMain());
    }

    private void navigateToMain() {
        startActivity(new Intent(requireActivity(), MainActivity.class));
        requireActivity().finish();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}