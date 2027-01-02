import java.lang.reflect.Method;

/**
 * Tells Android on the emulator that ear buds came or went, as its own audio tests do (the emulator has no socket for them):
 * app_process / Jack [kind, AudioDeviceInfo's number] [1 or 0]
 */
public class Jack {
    public static void main(String[] a) throws Exception {
        int kind = Integer.parseInt(a[0]);
        boolean come = a[1].equals("1");
        Object binder = Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "audio");
        Object audio = Class.forName("android.media.IAudioService$Stub").getMethod("asInterface", Class.forName("android.os.IBinder")).invoke(null, binder);
        Class<?> attributes = Class.forName("android.media.AudioDeviceAttributes");
        for (int role = 2; role >= 1; role--) { // plays, then records
            Object device = attributes.getConstructor(int.class, int.class, String.class).newInstance(role, kind, "");
            for (Method m : audio.getClass().getMethods()) {
                if (!m.getName().equals("setTestDeviceConnectionState")) continue;
                try {
                    m.invoke(audio, device, come);
                    System.out.println("role " + role + " kind " + kind + " " + come);
                } catch (java.lang.reflect.InvocationTargetException e) {
                    System.out.println("role " + role + " kind " + kind + ": " + e.getCause());
                }
            }
        }
    }
}
