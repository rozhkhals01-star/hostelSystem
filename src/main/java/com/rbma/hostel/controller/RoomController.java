package com.rbma.hostel.controller;

import com.rbma.hostel.domain.Room;
import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.service.RoomService;
import com.rbma.hostel.view.FormState;
import com.rbma.hostel.view.RoomView;
import com.rbma.hostel.web.Access;
import com.rbma.hostel.web.Request;
import com.rbma.hostel.web.Response;
import com.rbma.hostel.web.Router;

/** UC-03 Manage rooms and beds (US-02, US-09) and bed availability (US-10). */
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    public void register(Router router) {
        router.get("/rooms", Access.MANAGER, req -> Response.html(RoomView.list(req, roomService.listRooms())));
        router.get("/rooms/new", Access.MANAGER, req -> Response.html(RoomView.form(req, FormState.empty())));
        router.post("/rooms/new", Access.MANAGER, this::addRoom);
        router.get("/beds", Access.STAFF, req -> Response.html(RoomView.availability(req, roomService.getAvailability())));
    }

    private Response addRoom(Request req) {
        try {
            Room room = roomService.addRoom(req.param("roomNumber"), req.param("floor"), req.param("capacity"));
            req.flash("success", "Room " + room.getRoomNumber() + " added with " + room.getCapacity()
                    + " available beds.");
            return Response.redirect("/rooms");
        } catch (BusinessException e) {
            FormState form = FormState.from(req, "roomNumber", "floor", "capacity").withError(e.getField(), e.getMessage());
            return Response.html(400, RoomView.form(req, form));
        }
    }
}
