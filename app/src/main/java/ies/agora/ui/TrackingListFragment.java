package ies.agora.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.GridLayoutManager;
import ies.agora.R;
import ies.agora.databinding.FragmentTrackingBinding;
import ies.agora.viewmodel.MediaViewModel;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class TrackingListFragment extends Fragment {
    private MediaViewModel viewModel;
    private TrackingAdapter adapter;
    private FragmentTrackingBinding binding;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("d/M/yyyy", Locale.getDefault());

    private String filterType = "all";
    private Date filterDateFrom = null;
    private Date filterDateTo = null;
    private float filterMinRating = 0;

    private String currentOrderBy = "createdAt";
    private boolean isDescending = true;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTrackingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(MediaViewModel.class);

        binding.rvTrackingList.setLayoutManager(new GridLayoutManager(getContext(), 2));
        adapter = new TrackingAdapter(item -> {
            viewModel.selectTracking(item);
            Navigation.findNavController(view).navigate(R.id.action_trackingList_to_detail);
        });
        binding.rvTrackingList.setAdapter(adapter);

        binding.fabAddTracking.setOnClickListener(v -> Navigation.findNavController(v).navigate(R.id.addTrackingFragment));

        binding.etSearchTracking.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterType = "all"; filterDateFrom = null; filterDateTo = null; filterMinRating = 0;
                currentOrderBy = "";
                applyFiltersToFirestore();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnSearchTracking.setOnClickListener(v -> applyFiltersToFirestore());
        binding.btnAdvancedFilters.setOnClickListener(v -> showAdvancedFiltersDialog());
        binding.btnSort.setOnClickListener(v -> showSortDialog());

        applyFiltersToFirestore();
    }

    private void showSortDialog() {
        String[] options = {
                getString(R.string.order_date_desc),
                getString(R.string.order_date_asc),
                getString(R.string.order_rating_desc),
                getString(R.string.order_rating_asc)
        };
        new AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.sort))
                .setItems(options, (dialog, which) -> {
                    filterType = "all";
                    filterDateFrom = null;
                    filterDateTo = null;
                    filterMinRating = 0;
                    binding.etSearchTracking.setText("");

                    if (which == 0) { currentOrderBy = "createdAt"; isDescending = true; }
                    else if (which == 1) { currentOrderBy = "createdAt"; isDescending = false; }
                    else if (which == 2) { currentOrderBy = "rating"; isDescending = true; }
                    else if (which == 3) { currentOrderBy = "rating"; isDescending = false; }

                    applyFiltersToFirestore();
                }).show();
    }

    private void showAdvancedFiltersDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_advanced_filters, null);
        builder.setView(dialogView);

        AlertDialog dialog = builder.create();

        Spinner spinnerType = dialogView.findViewById(R.id.spinnerTypeFilter);
        TextView tvDateFrom = dialogView.findViewById(R.id.tvDateFromFilter);
        TextView tvDateTo = dialogView.findViewById(R.id.tvDateToFilter);
        RatingBar ratingBar = dialogView.findViewById(R.id.ratingBarFilter);
        Button btnReset = dialogView.findViewById(R.id.btnResetFiltersDialog);
        Button btnApply = dialogView.findViewById(R.id.btnApplyFiltersDialog);

        String[] types = {getString(R.string.all_types), getString(R.string.type_movie), getString(R.string.type_tv_show)};
        spinnerType.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, types));

        tvDateFrom.setOnClickListener(v -> showDatePicker(tvDateFrom, true));
        tvDateTo.setOnClickListener(v -> showDatePicker(tvDateTo, false));

        if("movie".equals(filterType)) spinnerType.setSelection(1);
        else if ("tv".equals(filterType)) spinnerType.setSelection(2);

        if (filterDateFrom != null) tvDateFrom.setText(dateFormat.format(filterDateFrom));
        if (filterDateTo != null) tvDateTo.setText(dateFormat.format(filterDateTo));
        ratingBar.setRating(filterMinRating);

        btnReset.setOnClickListener(v -> {
            filterType = "all";
            filterDateFrom = null;
            filterDateTo = null;
            filterMinRating = 0;
            currentOrderBy = "createdAt";
            isDescending = true;
            dialog.dismiss();
            applyFiltersToFirestore();
        });

        btnApply.setOnClickListener(v -> {
            currentOrderBy = "";
            binding.etSearchTracking.setText("");

            int typePos = spinnerType.getSelectedItemPosition();
            if(typePos == 0) filterType = "all";
            else if (typePos == 1) filterType = "movie";
            else filterType = "tv";

            filterMinRating = ratingBar.getRating();

            try {
                String fromStr = tvDateFrom.getText().toString().trim();
                if (!fromStr.isEmpty() && !fromStr.contains("dd") && !fromStr.contains("mm") && !fromStr.contains("aaaa")) {
                    filterDateFrom = dateFormat.parse(fromStr);
                } else {
                    filterDateFrom = null;
                }

                String toStr = tvDateTo.getText().toString().trim();
                if (!toStr.isEmpty() && !toStr.contains("dd") && !toStr.contains("mm") && !toStr.contains("aaaa")) {
                    filterDateTo = dateFormat.parse(toStr);
                } else {
                    filterDateTo = null;
                }
            } catch (ParseException e) {
                e.printStackTrace();
            }

            dialog.dismiss();
            applyFiltersToFirestore();
        });

        dialog.show();
    }

    private void showDatePicker(TextView textView, boolean isFrom) {
        Calendar cal = Calendar.getInstance();
        if (isFrom && filterDateFrom != null) cal.setTime(filterDateFrom);
        else if (!isFrom && filterDateTo != null) cal.setTime(filterDateTo);

        DatePickerDialog picker = new DatePickerDialog(requireContext(), (v, year, month, dayOfMonth) -> {
            Calendar selected = Calendar.getInstance();
            selected.set(year, month, dayOfMonth);
            String dateStr = dateFormat.format(selected.getTime());
            textView.setText(dateStr);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        picker.show();
    }

    private void applyFiltersToFirestore() {
        String searchQuery = binding.etSearchTracking.getText().toString().trim();
        Long fromMs = filterDateFrom != null ? filterDateFrom.getTime() : null;
        Long toMs = filterDateTo != null ? filterDateTo.getTime() : null;

        viewModel.getFilteredTrackingList(searchQuery, filterType, filterMinRating, fromMs, toMs, currentOrderBy, isDescending)
                .observe(getViewLifecycleOwner(), list -> {
                    if (list != null) adapter.setItems(list);
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}