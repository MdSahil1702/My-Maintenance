package Maintainance.User;

/**
 * One ROOM of an apartment. A room becomes a "registered member" once a resident
 * has claimed it (then username, name and phone are filled in).
 */
public class User {
    private String state, district, city, apartment, fname, lname, username, userpassword, pincode, phoneno, roomno, wing, uniquekey;

    public User(String state, String district, String city, String apartment, String fname, String lname,
                String username, String userpassword, String pincode, String phoneno, String roomno,
                String wing, String uniquekey) {
        this.state = state;
        this.district = district;
        this.city = city;
        this.apartment = apartment;
        this.fname = fname;
        this.lname = lname;
        this.username = username;
        this.userpassword = userpassword;
        this.pincode = pincode;
        this.phoneno = phoneno;
        this.roomno = roomno;
        this.wing = wing;
        this.uniquekey = uniquekey;
    }

    public boolean isRegistered() { return username != null; }

    /** "A-101", or just "101" when the building has no wings. */
    public String roomLabel() { return "-".equals(wing) ? roomno : wing + "-" + roomno; }

    public String fullName() { return isRegistered() ? fname + " " + lname : "(vacant)"; }

    public String getUniquekey() { return uniquekey; }
    public String getWing() { return wing; }
    public String getState() { return state; }
    public String getDistrict() { return district; }
    public String getCity() { return city; }
    public String getApartment() { return apartment; }
    public String getFname() { return fname; }
    public String getLname() { return lname; }
    public String getUsername() { return username; }
    public String getUserpassword() { return userpassword; }
    public String getPincode() { return pincode; }
    public String getPhoneno() { return phoneno; }
    public String getRoomno() { return roomno; }
}
