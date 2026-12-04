import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;

/**
 * Sound for WORDSNAKE.
 *
 * All sounds are generated in code (no sound files are needed):
 * every effect is built once from simple tones with a smooth fade,
 * which avoids the clicking of plain beeps.
 *
 * Sound effects and background music have separate ON/OFF switches.
 */
public class SoundManager {

    private static final float SAMPLE_RATE = 44100f;

    // 16-bit, mono, signed, little-endian
    private static final AudioFormat FORMAT =
            new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private static final int SINE = 0;
    private static final int TRIANGLE = 1;
    private static final int SOFT_SQUARE = 2;

    private static boolean soundEnabled = true;
    private static boolean musicEnabled = false;

    // The game asks for music while a game is running; it only plays
    // if the player also switched music ON in the settings.
    private static boolean musicWanted = false;

    private static final Object MUSIC_LOCK = new Object();
    private static Clip musicClip;
    private static byte[] musicData;

    // Effects are rendered once when the class loads
    private static final byte[] COLLECT = buildCollect();
    private static final byte[] WRONG = buildWrong();
    private static final byte[] COMPLETE = buildComplete();
    private static final byte[] COLLISION = buildCollision();
    private static final byte[] GAME_OVER = buildGameOver();
    private static final byte[] LEVEL_UP = buildLevelUp();

    // =========================================================
    // SETTINGS
    // =========================================================

    public static void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;
    }

    public static void setMusicEnabled(boolean enabled) {
        musicEnabled = enabled;

        if (enabled) {
            if (musicWanted) {
                startMusic();
            }
        } else {
            closeMusic();
        }
    }

    // =========================================================
    // SOUND EFFECTS
    // =========================================================

    public static void playCollect() {
        play(COLLECT);
    }

    public static void playWrong() {
        play(WRONG);
    }

    public static void playComplete() {
        play(COMPLETE);
    }

    public static void playCollision() {
        play(COLLISION);
    }

    public static void playGameOver() {
        play(GAME_OVER);
    }

    // Plays when the streak multiplier goes up
    public static void playLevelUp() {
        play(LEVEL_UP);
    }

    // Soft rising blip used while a completed word is revealed
    public static void playReveal(int step) {
        if (!soundEnabled) {
            return;
        }

        double pitch = 600 + 50 * Math.min(step, 16);
        double[] buffer = new double[samples(120)];
        addNote(buffer, 0, pitch, pitch, 70, 0.3, SINE, 4.0);
        play(toBytes(buffer));
    }

    // =========================================================
    // BACKGROUND MUSIC
    // =========================================================

    public static void startMusic() {
        synchronized (MUSIC_LOCK) {
            musicWanted = true;

            if (!musicEnabled || musicClip != null) {
                return;
            }
        }

        Thread thread = new Thread(SoundManager::openMusic);
        thread.setDaemon(true);
        thread.start();
    }

    public static void stopMusic() {
        synchronized (MUSIC_LOCK) {
            musicWanted = false;
        }

        closeMusic();
    }

    private static void openMusic() {
        synchronized (MUSIC_LOCK) {
            if (!musicWanted || !musicEnabled || musicClip != null) {
                return;
            }

            try {
                if (musicData == null) {
                    musicData = buildMusic();
                }

                Clip clip = AudioSystem.getClip();
                clip.open(FORMAT, musicData, 0, musicData.length);
                clip.loop(Clip.LOOP_CONTINUOUSLY);
                musicClip = clip;
            } catch (Exception e) {
                System.out.println("Music error: " + e.getMessage());
            }
        }
    }

    private static void closeMusic() {
        synchronized (MUSIC_LOCK) {
            if (musicClip != null) {
                musicClip.stop();
                musicClip.close();
                musicClip = null;
            }
        }
    }

    // =========================================================
    // PLAYBACK
    // =========================================================

    private static void play(byte[] data) {
        if (!soundEnabled) {
            return;
        }

        // Played on its own thread so the game never waits for audio
        Thread thread = new Thread(() -> {
            try {
                Clip clip = AudioSystem.getClip();
                clip.open(FORMAT, data, 0, data.length);

                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP) {
                        clip.close();
                    }
                });

                clip.start();
            } catch (Exception e) {
                System.out.println("Sound error: " + e.getMessage());
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    // =========================================================
    // THE SOUNDS
    // =========================================================

    private static byte[] buildCollect() {
        double[] buffer = new double[samples(260)];
        addNote(buffer, 0, 988, 988, 80, 0.5, SINE, 2.5);
        addNote(buffer, 60, 1319, 1319, 150, 0.5, SINE, 4.0);
        return toBytes(buffer);
    }

    private static byte[] buildWrong() {
        double[] buffer = new double[samples(420)];
        addNote(buffer, 0, 196, 130, 240, 0.45, SOFT_SQUARE, 2.0);
        addNote(buffer, 110, 147, 98, 220, 0.40, SOFT_SQUARE, 2.5);
        return toBytes(buffer);
    }

    private static byte[] buildComplete() {
        double[] buffer = new double[samples(1000)];
        addNote(buffer, 0, 523, 523, 160, 0.45, SINE, 2.5);
        addNote(buffer, 120, 659, 659, 160, 0.45, SINE, 2.5);
        addNote(buffer, 240, 784, 784, 160, 0.45, SINE, 2.5);
        addNote(buffer, 360, 1047, 1047, 480, 0.50, SINE, 3.0);
        addNote(buffer, 500, 2093, 2093, 200, 0.15, SINE, 4.0);
        return toBytes(buffer);
    }

    private static byte[] buildCollision() {
        double[] buffer = new double[samples(500)];
        addNoise(buffer, 0, 150, 0.5, 5.0);
        addNote(buffer, 0, 150, 55, 320, 0.8, SINE, 3.0);
        return toBytes(buffer);
    }

    private static byte[] buildGameOver() {
        double[] buffer = new double[samples(1500)];
        addNote(buffer, 0, 392, 392, 240, 0.5, TRIANGLE, 2.0);
        addNote(buffer, 220, 330, 330, 240, 0.5, TRIANGLE, 2.0);
        addNote(buffer, 440, 262, 262, 280, 0.5, TRIANGLE, 2.0);
        addNote(buffer, 680, 196, 196, 700, 0.55, TRIANGLE, 2.5);
        return toBytes(buffer);
    }

    private static byte[] buildLevelUp() {
        double[] buffer = new double[samples(520)];
        addNote(buffer, 0, 659, 659, 90, 0.45, SINE, 2.0);
        addNote(buffer, 60, 784, 784, 90, 0.45, SINE, 2.0);
        addNote(buffer, 120, 988, 988, 90, 0.45, SINE, 2.0);
        addNote(buffer, 180, 1319, 1319, 300, 0.50, SINE, 3.5);
        return toBytes(buffer);
    }

    // Calm looping tune: Am - F - C - G, a soft arpeggio over a bass note.
    // Notes wrap around the end of the buffer so the loop has no click.
    private static byte[] buildMusic() {
        double eighth = 0.3333;
        int bars = 4;
        int loopSamples = (int) (SAMPLE_RATE * eighth * 8 * bars);
        double[] buffer = new double[loopSamples];

        double[][] chords = {
                {220.00, 261.63, 329.63},   // Am
                {174.61, 220.00, 261.63},   // F
                {261.63, 329.63, 392.00},   // C
                {196.00, 246.94, 293.66}    // G
        };
        double[] bass = {110.00, 87.31, 130.81, 98.00};
        int[] pattern = {0, 1, 2, 1, 2, 1, 0, 1};

        for (int bar = 0; bar < bars; bar++) {
            for (int step = 0; step < 8; step++) {
                int start = (int) (1000 * eighth * (bar * 8 + step));
                double freq = chords[bar][pattern[step]];

                addNote(buffer, start, freq, freq, 420, 0.13, TRIANGLE, 3.0);

                if (step % 4 == 0) {
                    addNote(buffer, start, bass[bar], bass[bar], 650, 0.16, SINE, 2.0);
                }
            }
        }

        return toBytes(buffer);
    }

    // =========================================================
    // SYNTHESIS TOOLS
    // =========================================================

    private static int samples(int milliseconds) {
        return (int) (SAMPLE_RATE * milliseconds / 1000.0);
    }

    private static double wave(int type, double phase) {
        double cycle = phase - Math.floor(phase);

        switch (type) {
            case TRIANGLE:
                return cycle < 0.5 ? 4 * cycle - 1 : 3 - 4 * cycle;

            case SOFT_SQUARE:
                return Math.tanh(3 * Math.sin(2 * Math.PI * cycle));

            default:
                // A little second harmonic gives a bell-like tone
                return (Math.sin(2 * Math.PI * cycle)
                        + 0.25 * Math.sin(4 * Math.PI * cycle)) / 1.25;
        }
    }

    // Adds one tone to the buffer (mixing with what is already there).
    // startMs: when it starts   freq0/freq1: pitch at start and end (slide)
    // decay: how quickly it fades out (bigger = faster)
    private static void addNote(double[] buffer, int startMs,
                                double freq0, double freq1, int lengthMs,
                                double volume, int type, double decay) {

        int start = samples(startMs);
        int length = samples(lengthMs);
        int attack = Math.max(1, samples(4));
        int release = Math.max(1, samples(15));

        double phase = 0;

        for (int i = 0; i < length; i++) {
            double progress = i / (double) length;
            double frequency = freq0 + (freq1 - freq0) * progress;
            phase += frequency / SAMPLE_RATE;

            double envelope = Math.exp(-decay * progress);

            if (i < attack) {
                envelope *= i / (double) attack;
            }

            if (length - i < release) {
                envelope *= (length - i) / (double) release;
            }

            int index = (start + i) % buffer.length;
            buffer[index] += wave(type, phase) * envelope * volume;
        }
    }

    private static void addNoise(double[] buffer, int startMs, int lengthMs,
                                 double volume, double decay) {

        Random random = new Random(7);
        int start = samples(startMs);
        int length = samples(lengthMs);
        int attack = Math.max(1, samples(2));

        for (int i = 0; i < length; i++) {
            double progress = i / (double) length;
            double envelope = Math.exp(-decay * progress);

            if (i < attack) {
                envelope *= i / (double) attack;
            }

            int index = (start + i) % buffer.length;
            buffer[index] += (random.nextDouble() * 2 - 1) * envelope * volume;
        }
    }

    // Converts the mixed buffer to 16-bit audio, never louder than 90%
    private static byte[] toBytes(double[] buffer) {
        byte[] data = new byte[buffer.length * 2];

        for (int i = 0; i < buffer.length; i++) {
            double value = Math.max(-1.0, Math.min(1.0, buffer[i]));
            int sample = (int) (value * 0.9 * 32767);

            data[2 * i] = (byte) (sample & 0xFF);
            data[2 * i + 1] = (byte) ((sample >> 8) & 0xFF);
        }

        return data;
    }
}