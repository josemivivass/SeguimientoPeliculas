package ies.agora.ui;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.bumptech.glide.Glide;
import ies.agora.R;
import ies.agora.databinding.FragmentDetailBinding;
import ies.agora.viewmodel.MediaViewModel;

public class DetailFragment extends Fragment {
    private MediaViewModel viewModel;
    private FragmentDetailBinding binding;
    private String currentMediaType = "movie";
    private int currentMediaId = -1;
    private CommentAdapter commentAdapter;
    private MediaAdapter recommendationsAdapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MediaViewModel.class);

        binding.rvComments.setLayoutManager(new LinearLayoutManager(getContext()));
        commentAdapter = new CommentAdapter();
        binding.rvComments.setAdapter(commentAdapter);

        binding.rvRecommendations.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        recommendationsAdapter = new MediaAdapter(item -> viewModel.selectMedia(item), null);
        binding.rvRecommendations.setAdapter(recommendationsAdapter);

        viewModel.getSelectedMedia().observe(getViewLifecycleOwner(), item -> {
            if (item != null) {
                currentMediaType = item.getType();
                currentMediaId = item.getId();

                binding.tvDetailTitle.setText(item.getDisplayTitle());
                if (item.getOverview() != null && !item.getOverview().isEmpty()) {
                    binding.tvDetailOverview.setText(item.getOverview());
                } else {
                    binding.tvDetailOverview.setText("...");
                }

                if (item.getBackdropPath() != null) {
                    String url = item.getBackdropPath().startsWith("http") ? item.getBackdropPath() : "https://image.tmdb.org/t/p/w500" + item.getBackdropPath();
                    Glide.with(this).load(url).into(binding.ivDetailPoster);
                }

                binding.tvDetailTipo.setText("movie".equals(item.getType()) ? getString(R.string.type_movie) : getString(R.string.type_tv_show));
                binding.layoutTemporadas.setVisibility("movie".equals(item.getType()) ? View.GONE : View.VISIBLE);

                binding.btnAddToPending.setOnClickListener(v -> {
                    viewModel.saveToPendingFirestore(item);
                    Toast.makeText(getContext(), getString(R.string.added_to_pending), Toast.LENGTH_SHORT).show();
                });

                binding.btnSimilar.setOnClickListener(v -> {
                    Bundle bundle = new Bundle();
                    bundle.putInt("mediaId", currentMediaId);
                    bundle.putString("mediaType", currentMediaType);
                    bundle.putString("mediaTitle", binding.tvDetailTitle.getText().toString());
                    Navigation.findNavController(v).navigate(R.id.similarFragment, bundle);
                });

                viewModel.getComments(currentMediaId).observe(getViewLifecycleOwner(), comments -> {
                    commentAdapter.setComments(comments);
                });

                viewModel.getCommentCount().observe(getViewLifecycleOwner(), count -> {
                    binding.tvCommentsTitle.setText(getString(R.string.comments_count, count));
                });
            }
        });

        viewModel.getMediaDetail().observe(getViewLifecycleOwner(), detail -> {
            binding.layoutChips.removeAllViews();
            if (detail != null) {
                String apiTitle = detail.getTitle() != null ? detail.getTitle() : detail.getName();
                if (apiTitle != null && !apiTitle.isEmpty()) {
                    binding.tvDetailTitle.setText(apiTitle);
                }

                if (detail.getOverview() != null && !detail.getOverview().isEmpty()) {
                    binding.tvDetailOverview.setText(detail.getOverview());
                } else {
                    binding.tvDetailOverview.setText(getString(R.string.no_synopsis));
                }

                if (detail.getGenres() != null) {
                    int max = Math.min(detail.getGenres().size(), 3);
                    for (int i = 0; i < max; i++) {
                        TextView chip = new TextView(getContext());
                        chip.setText(detail.getGenres().get(i).getName());
                        chip.setBackgroundResource(R.drawable.bg_chip);
                        chip.setTextColor(Color.parseColor("#333333"));
                        chip.setTextSize(12);

                        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT
                        );
                        params.setMargins(0, 0, 16, 0);
                        chip.setLayoutParams(params);
                        binding.layoutChips.addView(chip);
                    }
                }

                if ("tv".equals(currentMediaType) && detail.getNumberOfSeasons() != null) {
                    binding.tvDetailTemporadas.setText(String.valueOf(detail.getNumberOfSeasons()));
                }

                if ("tv".equals(currentMediaType) && detail.getNetworks() != null && !detail.getNetworks().isEmpty()) {
                    binding.layoutPlataforma.setVisibility(View.VISIBLE);
                    binding.tvLabelPlataforma.setText(getString(R.string.platform));
                    binding.tvDetailPlataforma.setText(detail.getNetworks().get(0).getName());
                } else if ("movie".equals(currentMediaType) && detail.getProductionCompanies() != null && !detail.getProductionCompanies().isEmpty()) {
                    binding.layoutPlataforma.setVisibility(View.VISIBLE);
                    binding.tvLabelPlataforma.setText(getString(R.string.production_company));
                    binding.tvDetailPlataforma.setText(detail.getProductionCompanies().get(0).getName());
                } else {
                    binding.layoutPlataforma.setVisibility(View.GONE);
                }
            }
        });

        viewModel.getRecommendations().observe(getViewLifecycleOwner(), recommendations -> {
            if (recommendations != null) {
                recommendationsAdapter.setItems(recommendations);
            }
        });

        binding.btnTrailer.setOnClickListener(v -> {
            String key = viewModel.getTrailerKey().getValue();
            if (key != null) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=" + key)));
            } else {
                Toast.makeText(getContext(), getString(R.string.trailer_not_available), Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnSendComment.setOnClickListener(v -> {
            String text = binding.etComment.getText().toString().trim();
            if (!text.isEmpty() && currentMediaId != -1) {
                viewModel.addComment(currentMediaId, text);
                binding.etComment.setText("");
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}