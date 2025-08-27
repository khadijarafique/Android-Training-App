package com.codora.task;
import com.google.android.material.snackbar.Snackbar;
import android.Manifest;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Environment;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.codora.task.databinding.ActivityMainBinding;
import java.io.File;
import java.io.IOException;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private TextToSpeech tts;
    private MediaRecorder recorder;
    private File recorderFile;
    private static final int REQUEST_RECORD_AUDIO = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());


        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
            }
        });


        binding.fab.setOnClickListener(view ->
                Snackbar.make(view, "Replace with your own action", Snackbar.LENGTH_LONG)
                        .setAnchorView(R.id.fab)
                        .setAction("Action", null).show()
        );

        binding.submitButton.setOnClickListener(view -> {
            String message = binding.taskInput.getText().toString().trim();
            if (message.isEmpty()) {
                Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show();
                return;
            }

            File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            int nextNumber = getNextTaskNumber(dir);
            File file = new File(dir, "task" + nextNumber + ".mp3");
            int result = tts.synthesizeToFile(message, null, file, "ttsTask" + nextNumber);

            if (result == TextToSpeech.SUCCESS) {
                Toast.makeText(this, "MP3 saved:\n" + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
                showAllAudioFiles();
            } else {
                Toast.makeText(this, "Failed to save MP3", Toast.LENGTH_SHORT).show();
            }
        });


        binding.RecorderButton.setOnClickListener(v -> startRecording());

        binding.Recorder1Button.setOnClickListener(v -> stopRecording());

        showAllAudioFiles();
    }

    private void startRecording() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_RECORD_AUDIO);
            return;
        }


        try {
            File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (!dir.exists()) dir.mkdirs();

            int nextNumber = getNextRecorderNumber(dir);
            recorderFile = new File(dir, "recorder" + nextNumber + ".m4a");

            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setOutputFile(recorderFile.getAbsolutePath());

            recorder.prepare();
            recorder.start();

            Toast.makeText(this, "Recording started...", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Recording failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private int getNextRecorderNumber(File dir) {
        int maxNum = 0;
        File[] files = dir.listFiles((d, name) -> name.startsWith("recorder") && name.endsWith(".m4a"));
        if (files != null) {
            for (File f : files) {
                try {
                    String numStr = f.getName().replace("recorder", "").replace(".m4a", "");
                    int num = Integer.parseInt(numStr);
                    if (num > maxNum) {
                        maxNum = num;
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        return maxNum + 1;
    }

    private void stopRecording() {
        if (recorder != null) {
            recorder.stop();
            recorder.release();
            recorder = null;

            Toast.makeText(this, "Recording saved:\n" + recorderFile.getAbsolutePath(), Toast.LENGTH_LONG).show();
            showAllAudioFiles();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startRecording();
            } else {
                Toast.makeText(this, "Microphone permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private int getNextTaskNumber(File dir) {
        int maxNum = 0;
        File[] files = dir.listFiles((d, name) -> name.startsWith("task") && name.endsWith(".mp3"));
        if (files != null) {
            for (File f : files) {
                try {
                    String numStr = f.getName().replace("task", "").replace(".mp3", "");
                    int num = Integer.parseInt(numStr);
                    if (num > maxNum) {
                        maxNum = num;
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        return maxNum + 1;
    }

private void showAllAudioFiles() {
    File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
    binding.filesContainer.removeAllViews();
    if (dir != null && dir.exists()) {
        File[] files = dir.listFiles((d, name) -> name.endsWith(".mp3") || name.endsWith(".m4a"));
        if (files != null && files.length > 0) {
            for (File file : files) {
                TextView tv = new TextView(this);
                tv.setText(file.getName());
                tv.setTextSize(14);
                tv.setPadding(8, 8, 8, 8);
                tv.setBackgroundColor(0xFFEFEFEF);
                tv.setClickable(true);
                tv.setOnClickListener(v -> {
                    try {
                        MediaPlayer mediaPlayer = new MediaPlayer();
                        mediaPlayer.setDataSource(file.getAbsolutePath());
                        mediaPlayer.prepare();
                        mediaPlayer.start();
                        Toast.makeText(this, "Playing: " + file.getName(), Toast.LENGTH_SHORT).show();

                        // Release resources after playback finishes
                        mediaPlayer.setOnCompletionListener(mp -> {
                            mp.release();
                            Toast.makeText(this, "Finished playing", Toast.LENGTH_SHORT).show();
                        });
                    } catch (IOException e) {
                        e.printStackTrace();
                        Toast.makeText(this, "Error playing file", Toast.LENGTH_SHORT).show();
                    }
                });

                binding.filesContainer.addView(tv);
            }
        } else {
            TextView tv = new TextView(this);
            tv.setText("No audio files found");
            tv.setPadding(8, 8, 8, 8);
            binding.filesContainer.addView(tv);

        }
    }
}
    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}
