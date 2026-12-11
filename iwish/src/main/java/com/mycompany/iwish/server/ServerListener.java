/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.iwish.server;

/**
 *
 * @author COMPUMARTS
 */


public interface ServerListener {
    void onClientConnected(ClientHandler client);
    void onClientDisconnected(ClientHandler client);
    void onClientUserChanged(ClientHandler client);
//    void onRequestHandled(ClientHandler client, String line);
     

}