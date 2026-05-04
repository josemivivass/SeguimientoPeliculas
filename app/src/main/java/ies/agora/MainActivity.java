package ies.agora;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import ies.agora.api.RetrofitClient;
import ies.agora.databinding.ActivityMainBinding;
import ies.agora.utils.SettingsManager;

public class MainActivity extends AppCompatActivity {

    private NavController navController;
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SettingsManager prefs = new SettingsManager(this);
        AppCompatDelegate.setDefaultNightMode(prefs.getTheme());
        RetrofitClient.setLanguage(prefs.getLanguage());
        LocaleListCompat appLocale = LocaleListCompat.forLanguageTags(prefs.getLanguage());
        AppCompatDelegate.setApplicationLocales(appLocale);

        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (binding.toolbar != null) {
            setSupportActionBar(binding.toolbar);
        }

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
        }

        if (navController != null) {
            AppBarConfiguration appBarConfiguration = new AppBarConfiguration.Builder(
                    R.id.listFragment,
                    R.id.pendingFragment,
                    R.id.recommendationsFragment,
                    R.id.trackingListFragment
            ).build();

            if (getSupportActionBar() != null) {
                NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
            }

            NavigationUI.setupWithNavController(binding.bottomNavigation, navController);

            binding.bottomNavigation.setOnItemSelectedListener(item -> {
                boolean success = NavigationUI.onNavDestinationSelected(item, navController);
                if (!success) {
                    navController.popBackStack(item.getItemId(), false);
                    navController.navigate(item.getItemId());
                }
                return true;
            });
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        return (navController != null && navController.navigateUp()) || super.onSupportNavigateUp();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            if (navController != null) {
                return navController.navigateUp();
            }
        }

        if (navController != null) {
            boolean handled = NavigationUI.onNavDestinationSelected(item, navController);
            if (handled) {
                return true;
            }
        }

        if (item.getItemId() == R.id.settingsFragment || (item.getTitle() != null && item.getTitle().toString().equalsIgnoreCase("Ajustes"))) {
            navController.navigate(R.id.settingsFragment);
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}