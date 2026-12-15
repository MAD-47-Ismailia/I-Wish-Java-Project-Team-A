/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.server;

import com.mycompany.iwish.database.auth.User;
import com.mycompany.iwish.database.auth.UserDAO;
import java.sql.SQLException;
import java.util.*;

public class ClientListBuilder {

    public static List<ClientInfo> build() throws SQLException {
        Map<Integer, List<ClientHandler>> online = new HashMap<>();
        List<ClientHandler> guests = new ArrayList<>();

        for (ClientHandler c : ClientHandler.getClients()) {
            Integer id = c.getUserId();
            if (id == null) {
                guests.add(c);
            } else {
                online.computeIfAbsent(id, k -> new ArrayList<>()).add(c);
            }
        }

        List<ClientInfo> rows = new ArrayList<>();
        for (User u : new UserDAO().findAll()) {
            List<ClientHandler> conns = online.get(u.getUserId());
            if (conns == null) {
                rows.add(new ClientInfo(u.getUserId(), u.getFullName(),
                        "-", null, "Offline", null));
            } else {
                ClientHandler c = conns.get(0);
                rows.add(new ClientInfo(u.getUserId(), u.getFullName(),
                        c.getAddress(), c.getConnectedAt(), "Online",
                        () -> conns.forEach(ClientHandler::disconnect)));
            }
        }

        // connected but not logged in yet
        for (ClientHandler c : guests) {
            rows.add(new ClientInfo(c.getClientId(), "Guest",
                    c.getAddress(), c.getConnectedAt(), "Online", c::disconnect));
        }

        // online first
        rows.sort(Comparator.comparing((ClientInfo r) -> !r.getStatus().equals("Online")));
        return rows;
    }
}