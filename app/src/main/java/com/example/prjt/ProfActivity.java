package com.example.prjt;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

import android.graphics.drawable.ColorDrawable;

import android.view.ViewGroup;



public class ProfActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    DBHelper db;
    ListView absencesListView;
    SimpleCursorAdapter adapter;
    TextView txtProfName;

    private DrawerLayout drawerLayout;
    private ActionBarDrawerToggle toggle;
    private NavigationView navigationView;

    int professeurId;
    String professeurNom;

    private boolean isFilteredView = false;
    private String currentMatiereFilter = "";

    private String getProfessorEmail(int professeurId) {
        switch (professeurId) {
            case 1:
                return "sotanajim007@gmail.com";
            case 2:
                return "redmibdr@gmail.com";
            case 3:
                return "psbadr50@gmail.com";
            default:
                return "sotanajim007@gmail.com";
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_prof_new);

        db = new DBHelper(this);

        AutoRefuseService autoRefuseService = new AutoRefuseService(db);
        autoRefuseService.checkAndRefuseExpiredAbsences();

        absencesListView = findViewById(R.id.absences_list_view);
        txtProfName = findViewById(R.id.txtProfName);

        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setTitle("Tableau de bord");
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);

        toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar,
                R.string.navigation_drawer_open, R.string.navigation_drawer_close
        );
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
        navigationView.setNavigationItemSelectedListener(this);

        professeurId = getIntent().getIntExtra("professeur_id", -1);
        professeurNom = getIntent().getStringExtra("professeur_nom");

        if (professeurId == -1) {
            Toast.makeText(this, "Erreur: Professeur non identifié", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        View headerView = navigationView.getHeaderView(0);
        TextView navName = headerView.findViewById(R.id.nav_prof_name);
        navName.setText("Prof. " + professeurNom);

        txtProfName.setText("Prof. " + professeurNom);

        loadAllAbsences();

        absencesListView.setOnItemLongClickListener((parent, view, position, id) -> {
            showDeleteConfirmation((int) id);
            return true;
        });

        absencesListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                handleAbsenceClick((int) id);
            }
        });
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_profile) {
            showProfileDialog();
        } else if (id == R.id.nav_add_absence) {
            showAddAbsenceDialog();
        } else if (id == R.id.nav_view_absences) {
            showMatiereFilterDialog();
        } else if (id == R.id.nav_all_absences) {
            isFilteredView = false;
            currentMatiereFilter = "";
            loadAllAbsences();
            getSupportActionBar().setTitle("Toutes les absences");
        } else if (id == R.id.nav_logout) {
            logout();
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (toggle.onOptionsItemSelected(item)) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showProfileDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Profil Professeur");

        Cursor cursor = db.getProfesseurById(professeurId);
        StringBuilder profileInfo = new StringBuilder();

        if (cursor != null && cursor.moveToFirst()) {
            String nom = cursor.getString(cursor.getColumnIndexOrThrow("nom"));
            String login = cursor.getString(cursor.getColumnIndexOrThrow("login"));

            profileInfo.append("Nom: ").append(nom)
                    .append("\n\nLogin: ").append(login)
                    .append("\n\nID: ").append(professeurId);

            cursor.close();
        }

        Cursor matieresCursor = db.getMatieresByProfesseur(professeurId);
        if (matieresCursor != null && matieresCursor.getCount() > 0) {
            profileInfo.append("\n\nMatières enseignées:");
            while (matieresCursor.moveToNext()) {
                String matiere = matieresCursor.getString(matieresCursor.getColumnIndexOrThrow("nom_matiere"));
                profileInfo.append("\n• ").append(matiere);
            }
            matieresCursor.close();
        }

        Cursor statsCursor = db.getAbsenceStatsByProfessor(professeurId);
        if (statsCursor != null && statsCursor.getCount() > 0) {
            profileInfo.append("\n\nStatistiques des absences:");
            int totalAbsences = 0;
            while (statsCursor.moveToNext()) {
                String matiere = statsCursor.getString(statsCursor.getColumnIndexOrThrow("matiere"));
                int total = statsCursor.getInt(statsCursor.getColumnIndexOrThrow("total"));
                int validees = statsCursor.getInt(statsCursor.getColumnIndexOrThrow("validees"));
                int refusees = statsCursor.getInt(statsCursor.getColumnIndexOrThrow("refusees"));
                int enAttente = statsCursor.getInt(statsCursor.getColumnIndexOrThrow("en_attente"));

                profileInfo.append("\n\n").append(matiere).append(":")
                        .append("\n  • Total: ").append(total)
                        .append("\n  • Validées: ").append(validees)
                        .append("\n  • Refusées: ").append(refusees)
                        .append("\n  • En attente: ").append(enAttente);

                totalAbsences += total;
            }
            profileInfo.append("\n\nTotal général: ").append(totalAbsences).append(" absences");
            statsCursor.close();
        }

        builder.setMessage(profileInfo.toString());
        builder.setPositiveButton("OK", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        // Force white background and blue text
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.WHITE));
        TextView messageView = dialog.findViewById(android.R.id.message);
        if (messageView != null) {
            messageView.setTextColor(Color.parseColor("#212121"));
        }
        if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#0b009e"));
        }
    }

    private void showMatiereFilterDialog() {
        Cursor cursor = db.getMatieresByProfesseur(professeurId);
        final ArrayList<String> matieresList = new ArrayList<>();

        if (cursor != null && cursor.moveToFirst()) {
            do {
                String nomMatiere = cursor.getString(cursor.getColumnIndexOrThrow("nom_matiere"));
                matieresList.add(nomMatiere);
            } while (cursor.moveToNext());
            cursor.close();
        }

        if (matieresList.isEmpty()) {
            Toast.makeText(this, "Aucune matière trouvée", Toast.LENGTH_SHORT).show();
            return;
        }

        matieresList.add(0, "Toutes les matières");

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Filtrer par matière");

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_list_item_1, matieresList) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view.findViewById(android.R.id.text1);
                textView.setTextColor(Color.parseColor("#212121"));
                return view;
            }
        };

        builder.setAdapter(adapter, (dialog, which) -> {
            if (which == 0) {
                isFilteredView = false;
                currentMatiereFilter = "";
                loadAllAbsences();
                getSupportActionBar().setTitle("Toutes les absences");
            } else {
                String selectedMatiere = matieresList.get(which);
                isFilteredView = true;
                currentMatiereFilter = selectedMatiere;
                loadAbsencesByMatiere(selectedMatiere);
                getSupportActionBar().setTitle("Absences - " + selectedMatiere);
            }
        });

        builder.setNegativeButton("Annuler", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.WHITE));
        if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#2196F3"));
        }
    }

    private void loadAllAbsences() {
        Cursor cursor = db.getAbsencesByProfesseur(professeurId);
        updateAbsencesListView(cursor, "Aucune absence enregistrée");
    }

    private void loadAbsencesByMatiere(String matiere) {
        Cursor cursor = db.rawQuery(
                "SELECT id as _id, etudiant_nom, matiere, seance, date, justification, etat " +
                        "FROM absence WHERE professeur_id=? AND matiere=? ORDER BY date DESC",
                new String[]{String.valueOf(professeurId), matiere}
        );
        updateAbsencesListView(cursor, "Aucune absence pour " + matiere);
    }

    private void updateAbsencesListView(Cursor cursor, String emptyMessage) {
        if (cursor == null || cursor.getCount() == 0) {
            Toast.makeText(this, emptyMessage, Toast.LENGTH_SHORT).show();
            return;
        }

        String[] fromColumns = {"etudiant_nom", "matiere", "seance", "date", "etat"};
        int[] toViews = {R.id.txtEtudiant, R.id.txtMatiere, R.id.txtSeance, R.id.txtDate, R.id.txtEtat};

        adapter = new SimpleCursorAdapter(this, R.layout.item_absence, cursor, fromColumns, toViews, 0);

        adapter.setViewBinder((view, cursor1, columnIndex) -> {
            if (view.getId() == R.id.txtEtat) {
                String etat = cursor1.getString(columnIndex);
                TextView textView = (TextView) view;
                textView.setText(etat);

                switch (etat) {
                    case "Validée":
                        textView.setBackgroundColor(Color.parseColor("#1976D2"));
                        break;
                    case "Refusée":
                        textView.setBackgroundColor(Color.parseColor("#757575"));
                        break;
                    case "En attente":
                    case "En attente de validation":
                        textView.setBackgroundColor(Color.parseColor("#2196F3"));
                        break;
                    default:
                        textView.setBackgroundColor(Color.parseColor("#BDBDBD"));
                }
                textView.setTextColor(Color.WHITE);
                textView.setPadding(8, 4, 8, 4);
                return true;
            }
            return false;
        });

        absencesListView.setAdapter(adapter);
    }

    private void logout() {
        Intent intent = new Intent(ProfActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void handleAbsenceClick(int absenceId) {
        Cursor cursor = db.getAbsenceDetails(absenceId);
        if (cursor != null && cursor.moveToFirst()) {
            try {
                String etudiantNom = cursor.getString(cursor.getColumnIndexOrThrow("etudiant_nom"));
                String matiere = cursor.getString(cursor.getColumnIndexOrThrow("matiere"));
                String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
                String etat = cursor.getString(cursor.getColumnIndexOrThrow("etat"));
                String fichier = cursor.getString(cursor.getColumnIndexOrThrow("fichier"));
                int etudiantId = cursor.getInt(cursor.getColumnIndexOrThrow("etudiant_id"));

                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setTitle(etudiantNom)
                        .setMessage("Matière: " + matiere +
                                "\nDate: " + date +
                                "\nÉtat: " + etat);

                builder.setPositiveButton("Contacter", (dialog, which) -> {
                    contacterEtudiant(etudiantId);
                });

                if (etat.equals("En attente de validation") || etat.equals("En attente")) {
                    builder.setNeutralButton("Gérer justification", (dialog, which) -> {
                        showJustificationOptionsFixed(absenceId, etudiantNom, matiere, date, fichier);
                    });
                }

                builder.setNegativeButton("Fermer", null);

                AlertDialog dialog = builder.create();
                dialog.show();

                // Force white background and blue buttons
                dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.WHITE));
                TextView messageView = dialog.findViewById(android.R.id.message);
                if (messageView != null) {
                    messageView.setTextColor(Color.parseColor("#212121"));
                }
                if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#2196F3"));
                }
                if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#2196F3"));
                }
                if (dialog.getButton(AlertDialog.BUTTON_NEUTRAL) != null) {
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(Color.parseColor("#2196F3"));
                }

            } catch (Exception e) {
                Toast.makeText(this, "Erreur", Toast.LENGTH_SHORT).show();
            } finally {
                cursor.close();
            }
        }
    }


    private void showAddAbsenceDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_absence, null);
        builder.setView(dialogView);

        Spinner spinnerEtudiant = dialogView.findViewById(R.id.spinnerEtudiant);
        Spinner spinnerMatiere = dialogView.findViewById(R.id.spinnerMatiere);
        EditText editSeance = dialogView.findViewById(R.id.editSeance);
        EditText editDate = dialogView.findViewById(R.id.editDate);

        String dateAujourdhui = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        editDate.setText(dateAujourdhui);

        Cursor cursorEtudiants = db.getAllEtudiants();
        ArrayList<String> etudiantsList = new ArrayList<>();
        ArrayList<Integer> etudiantsIds = new ArrayList<>();

        if (cursorEtudiants != null && cursorEtudiants.moveToFirst()) {
            do {
                int id = cursorEtudiants.getInt(cursorEtudiants.getColumnIndexOrThrow("_id"));
                String nom = cursorEtudiants.getString(cursorEtudiants.getColumnIndexOrThrow("nom"));
                String groupe = cursorEtudiants.getString(cursorEtudiants.getColumnIndexOrThrow("groupe"));

                etudiantsList.add(nom + " (" + groupe + ")");
                etudiantsIds.add(id);
            } while (cursorEtudiants.moveToNext());
            cursorEtudiants.close();
        }

        ArrayAdapter<String> etudiantsAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, etudiantsList);
        etudiantsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerEtudiant.setAdapter(etudiantsAdapter);

        Cursor cursorMatieres = db.getMatieresByProfesseur(professeurId);
        ArrayList<String> matieresList = new ArrayList<>();

        if (cursorMatieres != null && cursorMatieres.moveToFirst()) {
            do {
                String nomMatiere = cursorMatieres.getString(cursorMatieres.getColumnIndexOrThrow("nom_matiere"));
                matieresList.add(nomMatiere);
            } while (cursorMatieres.moveToNext());
            cursorMatieres.close();
        }

        ArrayAdapter<String> matieresAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, matieresList);
        matieresAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMatiere.setAdapter(matieresAdapter);

        builder.setTitle("Ajouter une absence");
        builder.setPositiveButton("Ajouter", (dialog, which) -> {
            if (spinnerEtudiant.getSelectedItemPosition() == -1 ||
                    spinnerMatiere.getSelectedItemPosition() == -1) {
                Toast.makeText(this, "Veuillez remplir tous les champs", Toast.LENGTH_SHORT).show();
                return;
            }

            int etudiantId = etudiantsIds.get(spinnerEtudiant.getSelectedItemPosition());
            String etudiantNom = etudiantsList.get(spinnerEtudiant.getSelectedItemPosition());
            String matiere = spinnerMatiere.getSelectedItem().toString();
            String seance = editSeance.getText().toString();
            String date = editDate.getText().toString();

            boolean success = db.ajouterAbsence(
                    etudiantId,
                    etudiantNom.split(" \\(")[0],
                    professeurId,
                    professeurNom,
                    matiere,
                    seance,
                    date,
                    null,
                    null,
                    "En attente"
            );

            if (success) {
                Toast.makeText(this, "Absence ajoutée avec succès", Toast.LENGTH_SHORT).show();
                loadAllAbsences();
            } else {
                Toast.makeText(this, "Erreur lors de l'ajout", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Annuler", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void showDeleteConfirmation(final int absenceId) {
        Cursor cursor = db.getAbsenceDetails(absenceId);

        if (cursor != null && cursor.moveToFirst()) {
            String etudiantNom = cursor.getString(cursor.getColumnIndexOrThrow("etudiant_nom"));
            String matiere = cursor.getString(cursor.getColumnIndexOrThrow("matiere"));
            String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));
            cursor.close();

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("Supprimer l'absence");
            builder.setMessage("Voulez-vous vraiment supprimer cette absence ?\n\n" +
                    "Étudiant: " + etudiantNom + "\n" +
                    "Matière: " + matiere + "\n" +
                    "Date: " + date);

            builder.setPositiveButton("Supprimer", (dialog, which) -> {
                boolean success = db.supprimerAbsence(absenceId);
                if (success) {
                    Toast.makeText(this, "Absence supprimée", Toast.LENGTH_SHORT).show();
                    if (isFilteredView) {
                        loadAbsencesByMatiere(currentMatiereFilter);
                    } else {
                        loadAllAbsences();
                    }
                } else {
                    Toast.makeText(this, "Erreur lors de la suppression", Toast.LENGTH_SHORT).show();
                }
            });

            builder.setNegativeButton("Annuler", null);

            AlertDialog dialog = builder.create();
            dialog.show();

            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.WHITE));
            TextView messageView = dialog.findViewById(android.R.id.message);
            if (messageView != null) {
                messageView.setTextColor(Color.parseColor("#212121"));
            }
            if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#2196F3"));
            }
            if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#2196F3"));
            }
        } else {
            Toast.makeText(this, "Absence non trouvée", Toast.LENGTH_SHORT).show();
        }
    }

    private void showJustificationOptionsFixed(int absenceId, String etudiantNom, String matiere,
                                               String date, String fichierPath) {

        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(60, 60, 60, 60);
        layout.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("Gestion de la justification");
        title.setTextSize(20);
        title.setTextColor(Color.parseColor("#1976D2"));
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setPadding(0, 0, 0, 30);
        layout.addView(title);

        TextView details = new TextView(this);
        details.setText("Étudiant: " + etudiantNom +
                "\nMatière: " + matiere +
                "\nDate: " + date);
        details.setTextSize(16);
        details.setTextColor(Color.parseColor("#212121"));
        details.setPadding(0, 0, 0, 30);
        layout.addView(details);

        if (fichierPath != null && !fichierPath.isEmpty()) {
            Button btnView = new Button(this);
            btnView.setText("VOIR LE FICHIER");
            btnView.setTextColor(Color.WHITE);
            btnView.setBackgroundColor(Color.parseColor("#2196F3"));
            btnView.setPadding(30, 20, 30, 20);
            btnView.setOnClickListener(v -> {
                openPDFFile(fichierPath);
            });

            LinearLayout.LayoutParams viewParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            viewParams.setMargins(0, 0, 0, 20);
            btnView.setLayoutParams(viewParams);
            layout.addView(btnView);
        } else {
            TextView noFile = new TextView(this);
            noFile.setText("Aucun fichier de justification fourni");
            noFile.setTextColor(Color.parseColor("#757575"));
            noFile.setPadding(0, 0, 0, 20);
            layout.addView(noFile);
        }

        Button btnValidate = new Button(this);
        btnValidate.setText("VALIDER L'ABSENCE");
        btnValidate.setTextColor(Color.WHITE);
        btnValidate.setBackgroundColor(Color.parseColor("#2196F3"));
        btnValidate.setPadding(30, 20, 30, 20);
        btnValidate.setOnClickListener(v -> {
            if (db.updateAbsenceState(absenceId, "Validée")) {
                Toast.makeText(this, "Absence validée", Toast.LENGTH_SHORT).show();
                sendEmailToStudent(absenceId, "validée");
                loadAllAbsences();
            }
        });

        LinearLayout.LayoutParams validateParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        validateParams.setMargins(0, 0, 0, 20);
        btnValidate.setLayoutParams(validateParams);
        layout.addView(btnValidate);

        Button btnRefuse = new Button(this);
        btnRefuse.setText("REFUSER L'ABSENCE");
        btnRefuse.setTextColor(Color.WHITE);
        btnRefuse.setBackgroundColor(Color.parseColor("#757575"));
        btnRefuse.setPadding(30, 20, 30, 20);
        btnRefuse.setOnClickListener(v -> {
            if (db.updateAbsenceState(absenceId, "Refusée")) {
                Toast.makeText(this, "Absence refusée", Toast.LENGTH_SHORT).show();
                sendEmailToStudent(absenceId, "refusée");
                loadAllAbsences();
            }
        });
        layout.addView(btnRefuse);

        builder.setView(layout);
        builder.setNegativeButton("Fermer", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.WHITE));
        if (dialog.getButton(AlertDialog.BUTTON_NEGATIVE) != null) {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#2196F3"));
        }
    }

    private void openPDFFile(String fichierPath) {
        try {
            if (fichierPath == null || fichierPath.isEmpty()) {
                Toast.makeText(this, "Aucun fichier disponible", Toast.LENGTH_SHORT).show();
                return;
            }

            File file = new File(fichierPath);

            if (!file.exists()) {
                Toast.makeText(this,
                        "Fichier non trouvé: " + fichierPath,
                        Toast.LENGTH_LONG).show();
                return;
            }

            Uri fileUri = FileProvider.getUriForFile(
                    this,
                    "com.example.prjt.fileprovider",
                    file
            );

            String mimeType = getMimeType(fichierPath);

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(fileUri, mimeType);
            intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);

            try {
                startActivity(intent);
            } catch (ActivityNotFoundException e) {
                intent.setType("*/*");
                try {
                    startActivity(Intent.createChooser(intent, "Ouvrir le fichier avec"));
                } catch (Exception ex) {
                    Toast.makeText(this,
                            "Aucune application pour ouvrir ce type de fichier",
                            Toast.LENGTH_SHORT).show();
                }
            }

        } catch (Exception e) {
            Toast.makeText(this,
                    "Erreur: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    private String getMimeType(String filePath) {
        String extension = "";
        int i = filePath.lastIndexOf('.');
        if (i > 0) {
            extension = filePath.substring(i + 1).toLowerCase();
        }

        switch (extension) {
            case "pdf":
                return "application/pdf";
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "doc":
            case "docx":
                return "application/msword";
            case "txt":
                return "text/plain";
            default:
                return "*/*";
        }
    }

    private void sendEmailToStudent(int absenceId, String status) {
        Cursor cursor = db.getAbsenceDetails(absenceId);
        if (cursor != null && cursor.moveToFirst()) {
            try {
                int etudiantId = cursor.getInt(cursor.getColumnIndexOrThrow("etudiant_id"));
                String etudiantEmail = db.getEmailEtudiant(etudiantId);
                String profEmail = getProfessorEmail(professeurId);

                String matiere = cursor.getString(cursor.getColumnIndexOrThrow("matiere"));
                String date = cursor.getString(cursor.getColumnIndexOrThrow("date"));

                if (etudiantEmail != null && !etudiantEmail.isEmpty()) {
                    Intent emailIntent = new Intent(Intent.ACTION_SEND);
                    emailIntent.setType("message/rfc822");
                    emailIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{etudiantEmail});
                    emailIntent.putExtra(Intent.EXTRA_CC, new String[]{profEmail});
                    emailIntent.putExtra(Intent.EXTRA_SUBJECT,
                            "Décision sur votre absence - " + matiere);

                    String message = "Bonjour,\n\n" +
                            "Votre absence du " + date + " en " + matiere + " a été " + status + ".\n\n";

                    if (status.equals("validée")) {
                        message += "Votre justification a été acceptée.\n\n";
                    } else if (status.equals("refusée")) {
                        message += "Votre justification n'a pas été acceptée. " +
                                "Veuillez contacter l'administration pour plus d'informations.\n\n";
                    }

                    message += "Cordialement,\n" + professeurNom;

                    emailIntent.putExtra(Intent.EXTRA_TEXT, message);

                    try {
                        startActivity(Intent.createChooser(emailIntent, "Envoyer notification"));
                    } catch (android.content.ActivityNotFoundException ex) {
                        Toast.makeText(this, "Aucune application email trouvée", Toast.LENGTH_SHORT).show();
                    }
                }
            } catch (Exception e) {
                Toast.makeText(this, "Erreur email: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            } finally {
                cursor.close();
            }
        }
    }

    private void contacterEtudiant(int etudiantId) {
        String studentEmail = db.getEmailEtudiant(etudiantId);
        String profEmail = getProfessorEmail(professeurId);

        if (studentEmail != null && !studentEmail.isEmpty()) {
            Intent emailIntent = new Intent(Intent.ACTION_SEND);
            emailIntent.setType("message/rfc822");
            emailIntent.putExtra(Intent.EXTRA_EMAIL, new String[]{studentEmail});
            emailIntent.putExtra(Intent.EXTRA_CC, new String[]{profEmail});
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Concernant votre absence");
            emailIntent.putExtra(Intent.EXTRA_TEXT,
                    "Bonjour,\n\n" +
                            "Je vous contacte concernant votre absence.\n\n" +
                            "Cordialement,\n" + professeurNom);

            try {
                startActivity(Intent.createChooser(emailIntent, "Envoyer email à l'étudiant"));
            } catch (android.content.ActivityNotFoundException ex) {
                Toast.makeText(this, "Aucune application email trouvée", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Email de l'étudiant non disponible", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) {
            db.close();
        }
    }
}