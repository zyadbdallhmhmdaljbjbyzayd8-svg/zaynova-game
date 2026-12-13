extends Control

signal move_changed(value: Vector2)
signal action_pressed(action: String)

var active_touch := -1
var joystick_center := Vector2.ZERO
var joystick_value := Vector2.ZERO

func _ready() -> void:
    set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    mouse_filter = Control.MOUSE_FILTER_STOP
    queue_redraw()

func _draw() -> void:
    var center := Vector2(125, size.y - 135)
    draw_circle(center, 72, Color(0.12, 0.18, 0.3, 0.55))
    draw_arc(center, 72, 0, TAU, 64, Color(0.7, 0.75, 1.0, 0.9), 4)
    draw_circle(center + joystick_value * 45, 29, Color(0.35, 0.2, 0.85, 0.95))

    _draw_button(Vector2(size.x - 105, size.y - 125), "SHOOT", 45)
    _draw_button(Vector2(size.x - 220, size.y - 80), "PASS", 39)
    _draw_button(Vector2(size.x - 105, size.y - 245), "SPRINT", 39)

func _draw_button(pos: Vector2, label: String, radius: float) -> void:
    draw_circle(pos, radius, Color(0.12, 0.25, 0.65, 0.82))
    draw_arc(pos, radius, 0, TAU, 48, Color(0.8, 0.85, 1.0), 3)
    draw_string(
        ThemeDB.fallback_font,
        pos + Vector2(-42, 5),
        label,
        HORIZONTAL_ALIGNMENT_CENTER,
        84,
        13,
        Color.WHITE
    )

func _input(event: InputEvent) -> void:
    if event is InputEventScreenTouch:
        if event.pressed:
            if event.position.x < size.x * 0.45 and active_touch == -1:
                active_touch = event.index
                joystick_center = event.position
                _update_joystick(event.position)
            elif event.position.x >= size.x * 0.55:
                _action_at(event.position)
        elif event.index == active_touch:
            active_touch = -1
            joystick_value = Vector2.ZERO
            move_changed.emit(Vector2.ZERO)
            queue_redraw()

    elif event is InputEventScreenDrag and event.index == active_touch:
        _update_joystick(event.position)

func _update_joystick(pos: Vector2) -> void:
    joystick_value = ((pos - joystick_center) / 65.0).limit_length(1.0)
    move_changed.emit(joystick_value)
    queue_redraw()

func _action_at(pos: Vector2) -> void:
    if pos.distance_to(Vector2(size.x - 105, size.y - 125)) < 65:
        action_pressed.emit("shoot")
    elif pos.distance_to(Vector2(size.x - 220, size.y - 80)) < 60:
        action_pressed.emit("pass")
    elif pos.distance_to(Vector2(size.x - 105, size.y - 245)) < 60:
        action_pressed.emit("sprint")
