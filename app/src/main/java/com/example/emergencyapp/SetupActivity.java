package com.example.emergencyapp;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import com.google.android.material.textfield.TextInputLayout;

public class SetupActivity extends BaseActivity {

    private EditText etName, etBlood, etAllergies, etConditions, etNotes, etContactName, etContactPhone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        etName = findViewById(R.id.etName);
        etBlood = findViewById(R.id.etBlood);
        etAllergies = findViewById(R.id.etAllergies);
        etConditions = findViewById(R.id.etConditions);
        etNotes = findViewById(R.id.etNotes);
        etContactName = findViewById(R.id.etContactName);
        etContactPhone = findViewById(R.id.etContactPhone);

        // Pre-fill if the user is editing an existing Medical ID.
        etName.setText(Profile.get(this, "name"));
        etBlood.setText(Profile.get(this, "blood"));
        etAllergies.setText(Profile.get(this, "allergies"));
        etConditions.setText(Profile.get(this, "conditions"));
        etNotes.setText(Profile.get(this, "notes"));
        etContactName.setText(Profile.get(this, "contactName"));
        etContactPhone.setText(Profile.get(this, "contactPhone"));

        findViewById(R.id.btnSave).setOnClickListener(v -> save());
    }

    private void save() {
        String name = etName.getText().toString().trim();
        String phone = etContactPhone.getText().toString().trim();

        TextInputLayout tilName = findViewById(R.id.tilName);
        TextInputLayout tilPhone = findViewById(R.id.tilContactPhone);
        tilName.setError(name.isEmpty() ? "Enter your name" : null);
        tilPhone.setError(SosRules.isValidPhone(phone) ? null : "Enter a phone number with 3 to 15 digits");
        if (tilName.getError() != null || tilPhone.getError() != null) {
            (tilName.getError() != null ? etName : etContactPhone).requestFocus();
            return;
        }

        Profile.save(this, name,
                etBlood.getText().toString().trim(),
                etAllergies.getText().toString().trim(),
                etConditions.getText().toString().trim(),
                etNotes.getText().toString().trim(),
                etContactName.getText().toString().trim(),
                phone);

        Toast.makeText(this, "Medical Report saved", Toast.LENGTH_SHORT).show(); // stays visible after finish()
        finish(); // go back to the main screen
    }
}
