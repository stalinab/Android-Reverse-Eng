import java.io.*;
import java.security.*;
import java.security.cert.*;
import java.util.jar.*;
import java.util.*;

public class ExtractCertMD5 {
    public static void main(String[] args) throws Exception {
        JarFile jar = new JarFile(args[0]);
        // Read a signed entry to trigger cert verification
        JarEntry entry = jar.getJarEntry("AndroidManifest.xml");
        InputStream is = jar.getInputStream(entry);
        byte[] buffer = new byte[8192];
        while (is.read(buffer) != -1) {} // Must read fully to get certs
        is.close();
        
        java.security.cert.Certificate[] certs = entry.getCertificates();
        if (certs != null && certs.length > 0) {
            byte[] certBytes = certs[0].getEncoded();
            System.out.println("Cert DER length: " + certBytes.length);
            
            // Calculate MD5 like Android's c/d class
            MessageDigest md5 = MessageDigest.getInstance("MD5");
            md5.reset();
            md5.update(certBytes);
            byte[] digest = md5.digest();
            
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                String hex = Integer.toHexString(b & 0xff);
                if (hex.length() == 1) sb.append("0");
                sb.append(hex);
            }
            System.out.println("MD5 (upper): " + sb.toString().toUpperCase());
        } else {
            System.out.println("No certificates found");
        }
        jar.close();
    }
}
