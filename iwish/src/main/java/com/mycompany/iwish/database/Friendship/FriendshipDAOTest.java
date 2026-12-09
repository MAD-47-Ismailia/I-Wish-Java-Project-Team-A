/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.database.Friendship;

/**
 *
 * @author COMPUMARTS
 */



import java.util.List;

/**
 * Run this class (Run File / Shift+F6). Needs i_wish.sql + seed_test_data.sql loaded first.
 * It prints OK or FAIL for each check, and undoes every change it makes, so you can run it again.
 */
public class FriendshipDAOTest {

    private static int passed = 0, failed = 0;

    private static void check(String name, boolean ok) {
        if (ok) { passed++; System.out.println("OK    " + name); }
        else    { failed++; System.out.println("FAIL  " + name); }
    }

    public static void main(String[] args) throws Exception {
        FriendshipDAO dao = new FriendshipDAO();
        int me = 1;

        // ---------- READ ----------
        List<Friendship> friends = dao.findAcceptedByUser(me);
        check("user 1 has 3 accepted friends", friends.size() == 3);

        // Marcus (id 3) sent the request TO me, so getOtherUserId must still return 3
        boolean marcusFound = false;
        for (Friendship f : friends) {
            if (f.getOtherUserId(me) == 3) marcusFound = true;
        }
        check("friendship in the reverse direction (Marcus) is found", marcusFound);

        check("Sophie (2) has 3 wishes", dao.countWishes(2) == 3);
        check("Marcus (3) has 2 wishes", dao.countWishes(3) == 2);
        check("Ava (4) has 4 wishes",    dao.countWishes(4) == 4);
        check("getUserName(2) is Sophie Chen", "Sophie Chen".equals(dao.getUserName(2)));

        List<Friendship> pending = dao.findPendingForReceiver(me);
        check("2 pending requests for user 1", pending.size() == 2);

        check("existsBetween(1,2) true  (friends)",          dao.existsBetween(1, 2));
        check("existsBetween(2,1) true  (other direction)",  dao.existsBetween(2, 1));
        check("existsBetween(1,7) true  (my pending request)", dao.existsBetween(1, 7));
        check("existsBetween(1,8) false (no relation)",      !dao.existsBetween(1, 8));

        check("findUserIdByEmail(maya@test.com) = 8", dao.findUserIdByEmail("maya@test.com") == 8);
        check("findUserIdByEmail(nobody@x.com) = -1", dao.findUserIdByEmail("nobody@x.com") == -1);

        // ---------- INSERT ----------
        check("insert request 1 -> 8", dao.insert(new Friendship(1, 8, "PENDING", null)));
        check("existsBetween(1,8) is now true", dao.existsBetween(1, 8));
        check("user 8 now has 1 pending request", dao.findPendingForReceiver(8).size() == 1);

        // ---------- DELETE (also cleans up the insert above) ----------
        check("delete request 1 -> 8", dao.delete(1, 8));
        check("existsBetween(1,8) false again", !dao.existsBetween(1, 8));

        // ---------- UPDATE (Accept) ----------
        check("accept Olivia's request (5 -> 1)", dao.updateStatus(5, 1, "ACCEPTED"));
        check("user 1 now has 4 friends", dao.findAcceptedByUser(me).size() == 4);
        check("only 1 pending request left", dao.findPendingForReceiver(me).size() == 1);

        // undo the accept
        dao.updateStatus(5, 1, "PENDING");
        check("undo: back to 3 friends", dao.findAcceptedByUser(me).size() == 3);

        System.out.println();
        System.out.println("Passed: " + passed + "   Failed: " + failed);
    }
}