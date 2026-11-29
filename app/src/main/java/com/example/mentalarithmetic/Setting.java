package com.example.mentalarithmetic;

import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

public class Setting extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setting);
        SystemBarInsets.apply(this);

        Button buttonSetting = (Button)findViewById(R.id.submit_setting);
        Button buttonReturn = (Button)findViewById(R.id.return_setting);
        buttonReturn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Go back to the MainActivity already underneath instead of stacking a new one.
                finish();
            }
        });

        //Implement spinner for selecting game mode
        Spinner gamemode = (Spinner) findViewById(R.id.spinner_gameplay);
        String[] items = new String[]{"Addition Only", "Subtraction", "May have negative value"};
        //create an adapter to describe how the items are displayed, adapters are used in several places in android.
        //There are multiple variations of this, but this is the basic variant.
        ArrayAdapter<String> adapter = new ArrayAdapter<>(Setting.this, android.R.layout.simple_spinner_dropdown_item, items);
        //set the spinners adapter to the previously created one.
        gamemode.setAdapter(adapter);

        buttonSetting.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                EditText text_digit = (EditText) findViewById(R.id.edittext_digit);
                EditText totalnumber = (EditText) findViewById(R.id.edittext_totalnumber);

                // An empty field keeps the previously saved value.
                int digits = readInRange(text_digit, 1, Start.MAX_DIGITS);
                int amount = readInRange(totalnumber, 1, Start.MAX_NUMBERS);
                if (digits == INVALID || amount == INVALID) {
                    return; // stay on this screen; the field shows what is wrong
                }

                SharedPreferences.Editor editor = getSharedPreferences("MyPrefs", MODE_PRIVATE).edit();
                if (digits != EMPTY)
                    editor.putInt("text_digit", digits);
                if (amount != EMPTY)
                    editor.putInt("totalnumber", amount);
                editor.putString("gamemode",gamemode.getSelectedItem().toString());
                editor.apply();

                System.out.println(gamemode.getSelectedItem().toString());

                finish();
            }
        });
    }

    // Results of readInRange other than a valid value. Both are below 1, the smallest valid min.
    private static final int EMPTY = 0;
    private static final int INVALID = -1;

    /**
     * Reads a number from {@code field}. Returns {@link #EMPTY} when the field is empty, the number
     * when it is within [min, max] (min must be >= 1), or {@link #INVALID} after showing an error
     * on the field.
     */
    private static int readInRange(EditText field, int min, int max) {
        String text = field.getText().toString().trim();
        if (text.isEmpty()) {
            return EMPTY;
        }
        try {
            int value = Integer.parseInt(text);
            if (value >= min && value <= max) {
                return value;
            }
        } catch (NumberFormatException ignored) {
            // too long to fit in an int: fall through to the error below
        }
        field.setError("Enter a number from " + min + " to " + max);
        field.requestFocus(); // the error text only pops up on the focused field
        return INVALID;
    }
}