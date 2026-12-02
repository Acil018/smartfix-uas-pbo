package smartfix.model;

/** Petugas layanan. Login memakai username dan password yang disimpan sebagai hash. */
public class Admin extends Pengguna {

    private String username;
    private String passwordHash;

    public Admin(String id, String nama, String noHp, String username, String passwordHash) {
        super(id, nama, noHp);
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }

    public boolean verifikasiLogin(String user, String pass) {
        return user != null && pass != null
                && username.equals(user)
                && passwordHash.equals(hash(pass));
    }

    @Override
    public String getPeran() { return "Admin"; }
}
