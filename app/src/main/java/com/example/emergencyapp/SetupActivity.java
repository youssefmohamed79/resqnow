package com.example.emergencyapp;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;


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

        if (name.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "Name and SOS contact phone are required", Toast.LENGTH_SHORT).show();
            return;
        }

        Profile.save(this, name,
                etBlood.getText().toString().trim(),
                etAllergies.getText().toString().trim(),
                etConditions.getText().toString().trim(),
                etNotes.getText().toString().trim(),
                etContactName.getText().toString().trim(),
                phone);

        Toast.makeText(this, "Medical Report saved", Toast.LENGTH_SHORT).show();
        finish(); // go back to the main screen
    }
}
