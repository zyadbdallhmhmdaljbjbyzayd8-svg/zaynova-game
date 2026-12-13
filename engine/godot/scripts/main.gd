extends Node3D

const FIELD_X := 105.0
const FIELD_Z := 68.0
const HALF_X := FIELD_X / 2.0
const HALF_Z := FIELD_Z / 2.0
const PLAYER_SPEED := 8.0
const SPRINT_SPEED := 12.0
const MATCH_LENGTH := 300.0

var player: CharacterBody3D
var ball: RigidBody3D
var camera: Camera3D
var controls: Control
var score_label: Label
var timer_label: Label
var message_label: Label

var home_players: Array[CharacterBody3D] = []
var away_players: Array[CharacterBody3D] = []
var keepers: Array[CharacterBody3D] = []

var move_input := Vector2.ZERO
var sprinting := false
var match_time := MATCH_LENGTH
var home_score := 0
var away_score := 0
var match_running := true
var goal_pause := 0.0

func _ready() -> void:
    _build_environment()
    _build_pitch()
    _build_goals()
    _build_teams()
    _build_ball()
    _build_camera()
    _build_hud()
    _update_score()

func _process(delta: float) -> void:
    if match_running:
        match_time = maxf(0.0, match_time - delta)
        if match_time <= 0.0:
            match_running = false
            message_label.text = "FULL TIME"
        _update_timer()

    if goal_pause > 0.0:
        goal_pause -= delta
        if goal_pause <= 0.0:
            _reset_positions()

func _physics_process(delta: float) -> void:
    if not is_instance_valid(player):
        return

    if match_running and goal_pause <= 0.0:
        _move_user(delta)
        _move_ai(delta)
        _move_goalkeepers(delta)
        _check_goal()

    _update_camera()

func _build_environment() -> void:
    var env := Environment.new()
    env.background_mode = Environment.BG_COLOR
    env.background_color = Color(0.025, 0.035, 0.075)
    env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
    env.ambient_light_color = Color(0.75, 0.78, 0.9)
    env.ambient_light_energy = 0.9

    var world := WorldEnvironment.new()
    world.environment = env
    add_child(world)

    var light := DirectionalLight3D.new()
    light.rotation_degrees = Vector3(-55, -25, 0)
    light.light_energy = 1.4
    add_child(light)

func _material(color: Color) -> StandardMaterial3D:
    var mat := StandardMaterial3D.new()
    mat.albedo_color = color
    mat.roughness = 0.8
    return mat

func _box(parent: Node, pos: Vector3, dimensions: Vector3,
        color: Color) -> MeshInstance3D:
    var mesh := BoxMesh.new()
    mesh.size = dimensions
    var instance := MeshInstance3D.new()
    instance.mesh = mesh
    instance.material_override = _material(color)
    instance.position = pos
    parent.add_child(instance)
    return instance

func _build_pitch() -> void:
    var ground := StaticBody3D.new()
    ground.name = "PitchGround"

    var collision := CollisionShape3D.new()
    var ground_shape := BoxShape3D.new()
    ground_shape.size = Vector3(FIELD_X, 0.4, FIELD_Z)
    collision.shape = ground_shape
    collision.position.y = -0.2
    ground.add_child(collision)

    var grass := MeshInstance3D.new()
    var grass_mesh := BoxMesh.new()
    grass_mesh.size = Vector3(FIELD_X, 0.4, FIELD_Z)
    grass.mesh = grass_mesh
    grass.material_override = _material(Color(0.07, 0.34, 0.13))
    grass.position.y = -0.2
    ground.add_child(grass)
    add_child(ground)

    var white := Color(0.94, 0.96, 0.92)
    _box(self, Vector3(0, 0.025, 0),
        Vector3(0.14, 0.04, FIELD_Z), white)
    _box(self, Vector3(0, 0.025, -HALF_Z),
        Vector3(FIELD_X, 0.04, 0.14), white)
    _box(self, Vector3(0, 0.025, HALF_Z),
        Vector3(FIELD_X, 0.04, 0.14), white)
    _box(self, Vector3(-HALF_X, 0.025, 0),
        Vector3(0.14, 0.04, FIELD_Z), white)
    _box(self, Vector3(HALF_X, 0.025, 0),
        Vector3(0.14, 0.04, FIELD_Z), white)

    _box(self, Vector3(0, 0.025, 0),
        Vector3(0.12, 0.04, FIELD_Z), white)

    var circle := MeshInstance3D.new()
    var torus := TorusMesh.new()
    torus.inner_radius = 9.8
    torus.outer_radius = 10.0
    circle.mesh = torus
    circle.position.y = 0.06
    circle.rotation_degrees.x = 90
    circle.material_override = _material(white)
    add_child(circle)

    _box(self, Vector3(0, 0.03, -HALF_Z + 5),
        Vector3(40, 0.04, 0.12), white)
    _box(self, Vector3(0, 0.03, HALF_Z - 5),
        Vector3(40, 0.04, 0.12), white)

func _build_goals() -> void:
    var white := Color(0.95, 0.95, 0.95)

    for z in [-HALF_Z - 2.0, HALF_Z + 2.0]:
        _box(self, Vector3(-3.7, 1.2, z),
            Vector3(0.18, 2.4, 0.18), white)
        _box(self, Vector3(3.7, 1.2, z),
            Vector3(0.18, 2.4, 0.18), white)
        _box(self, Vector3(0, 2.4, z),
            Vector3(7.4, 0.18, 0.18), white)

func _make_player(pos: Vector3, color: Color,
        is_user := false, is_keeper := false) -> CharacterBody3D:
    var body := CharacterBody3D.new()
    body.position = pos
    body.name = "Player"

    var shape := CapsuleShape3D.new()
    shape.radius = 0.48
    shape.height = 1.9

    var collision := CollisionShape3D.new()
    collision.shape = shape
    collision.position.y = 0.95
    body.add_child(collision)

    var model := MeshInstance3D.new()
    var capsule := CapsuleMesh.new()
    capsule.radius = 0.48
    capsule.height = 1.9
    model.mesh = capsule
    model.material_override = _material(color)
    model.position.y = 0.95
    body.add_child(model)

    var head := MeshInstance3D.new()
    var head_mesh := SphereMesh.new()
    head_mesh.radius = 0.25
    head_mesh.height = 0.5
    head.mesh = head_mesh
    head.position.y = 2.0
    head.material_override = _material(Color(0.85, 0.67, 0.52))
    body.add_child(head)

    add_child(body)

    if is_user:
        player = body
    if is_keeper:
        keepers.append(body)

    return body

func _build_teams() -> void:
    var home_positions := [
        Vector3(0,0,12),
        Vector3(-15,0,10), Vector3(15,0,10),
        Vector3(-30,0,0), Vector3(-10,0,0),
        Vector3(10,0,0), Vector3(30,0,0),
        Vector3(-15,0,-15), Vector3(15,0,-15),
        Vector3(0,0,-25)
    ]

    var away_positions := [
        Vector3(-15,0,-10), Vector3(15,0,-10),
        Vector3(-30,0,0), Vector3(-10,0,0),
        Vector3(10,0,0), Vector3(30,0,0),
        Vector3(-15,0,15), Vector3(15,0,15),
        Vector3(0,0,25), Vector3(-35,0,-25),
        Vector3(35,0,-25)
    ]

    for i in range(home_positions.size()):
        var p := _make_player(home_positions[i],
            Color(0.32, 0.12, 0.88), i == 0, i == 1)
        home_players.append(p)

    for pos in away_positions:
        away_players.append(_make_player(pos,
            Color(0.85, 0.12, 0.14)))

    # One goalkeeper for each side.
    var home_keeper := _make_player(
        Vector3(0, 0, HALF_Z - 3), Color(0.95, 0.75, 0.1), false, true)
    var away_keeper := _make_player(
        Vector3(0, 0, -HALF_Z + 3), Color(0.1, 0.8, 0.85), false, true)
    home_keeper.name = "HomeGoalkeeper"
    away_keeper.name = "AwayGoalkeeper"

func _build_ball() -> void:
    ball = RigidBody3D.new()
    ball.name = "Football"
    ball.position = Vector3(0, 0.5, 5)
    ball.mass = 0.45
    ball.linear_damp = 0.7
    ball.angular_damp = 0.6
    ball.continuous_cd = true

    var shape := SphereShape3D.new()
    shape.radius = 0.38

    var collision := CollisionShape3D.new()
    collision.shape = shape
    ball.add_child(collision)

    var visual := MeshInstance3D.new()
    var sphere := SphereMesh.new()
    sphere.radius = 0.38
    sphere.height = 0.76
    visual.mesh = sphere
    visual.material_override = _material(Color.WHITE)
    ball.add_child(visual)

    add_child(ball)

func _build_camera() -> void:
    camera = Camera3D.new()
    camera.current = true
    camera.fov = 65
    add_child(camera)
    _update_camera()

func _update_camera() -> void:
    if not is_instance_valid(player):
        return
    var target := player.global_position
    camera.global_position = target + Vector3(0, 22, 27)
    camera.look_at(target + Vector3(0, 0, -7), Vector3.UP)

func _build_hud() -> void:
    var hud := CanvasLayer.new()
    add_child(hud)

    score_label = Label.new()
    score_label.position = Vector2(20, 15)
    score_label.add_theme_font_size_override("font_size", 25)
    score_label.add_theme_color_override("font_color", Color.WHITE)
    hud.add_child(score_label)

    timer_label = Label.new()
    timer_label.position = Vector2(20, 48)
    timer_label.add_theme_font_size_override("font_size", 20)
    timer_label.add_theme_color_override("font_color", Color.WHITE)
    hud.add_child(timer_label)

    message_label = Label.new()
    message_label.position = Vector2(0, 100)
    message_label.size = Vector2(1280, 60)
    message_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
    message_label.add_theme_font_size_override("font_size", 30)
    message_label.add_theme_color_override("font_color", Color.YELLOW)
    hud.add_child(message_label)

    var controls_script = load("res://scripts/touch_controls.gd")
    controls = controls_script.new()
    controls.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    controls.move_changed.connect(_on_move_changed)
    controls.action_pressed.connect(_on_action_pressed)
    hud.add_child(controls)

    _update_timer()

func _update_score() -> void:
    score_label.text = "ZAYED NOVA FC     %d - %d     OPPONENT" % [
        home_score, away_score
    ]

func _update_timer() -> void:
    if not is_instance_valid(timer_label):
        return
    var seconds := int(ceil(match_time))
    timer_label.text = "%02d:%02d" % [seconds / 60, seconds % 60]

func _on_move_changed(value: Vector2) -> void:
    move_input = value

func _on_action_pressed(action: String) -> void:
    if not match_running or goal_pause > 0.0:
        return
    match action:
        "shoot":
            _kick(27.0)
        "pass":
            _kick(13.0)
        "sprint":
            sprinting = not sprinting

func _move_user(delta: float) -> void:
    var direction := Vector3(move_input.x, 0, move_input.y)

    if Input.is_key_pressed(KEY_LEFT) or Input.is_key_pressed(KEY_A):
        direction.x -= 1
    if Input.is_key_pressed(KEY_RIGHT) or Input.is_key_pressed(KEY_D):
        direction.x += 1
    if Input.is_key_pressed(KEY_UP) or Input.is_key_pressed(KEY_W):
        direction.z -= 1
    if Input.is_key_pressed(KEY_DOWN) or Input.is_key_pressed(KEY_S):
        direction.z += 1

    direction = direction.normalized()
    var speed := SPRINT_SPEED if sprinting or Input.is_key_pressed(KEY_SHIFT) else PLAYER_SPEED

    player.velocity.x = direction.x * speed
    player.velocity.z = direction.z * speed
    player.velocity.y = -1.0 if player.is_on_floor() else player.velocity.y - 24.0 * delta
    player.move_and_slide()

    player.position.x = clampf(player.position.x, -HALF_X + 1, HALF_X - 1)
    player.position.z = clampf(player.position.z, -HALF_Z + 1, HALF_Z - 1)

func _move_ai(delta: float) -> void:
    for i in range(away_players.size()):
        var opponent := away_players[i]
        if not is_instance_valid(opponent):
            continue

        var target := ball.global_position
        var offset := target - opponent.global_position
        offset.y = 0

        var desired := Vector3.ZERO
        if offset.length() > 2.0:
            desired = offset.normalized()

        opponent.velocity.x = desired.x * 5.0
        opponent.velocity.z = desired.z * 5.0
        opponent.velocity.y = -1.0 if opponent.is_on_floor() else opponent.velocity.y - 20.0 * delta
        opponent.move_and_slide()

        opponent.position.x = clampf(opponent.position.x, -HALF_X + 1, HALF_X - 1)
        opponent.position.z = clampf(opponent.position.z, -HALF_Z + 1, HALF_Z - 1)

    # Home teammates follow a simple formation around the ball.
    for i in range(home_players.size()):
        var teammate := home_players[i]
        if teammate == player:
            continue
        if not is_instance_valid(teammate):
            continue

        var target := Vector3(
            clampf(ball.global_position.x * 0.35, -30, 30),
            0,
            clampf(ball.global_position.z + 8.0 + float(i) * 1.5, -28, 28)
        )
        var direction := target - teammate.global_position
        direction.y = 0
        if direction.length() > 2.5:
            direction = direction.normalized()
            teammate.velocity.x = direction.x * 3.0
            teammate.velocity.z = direction.z * 3.0
            teammate.velocity.y = -1.0 if teammate.is_on_floor() else teammate.velocity.y - 20.0 * delta
            teammate.move_and_slide()

func _move_goalkeepers(delta: float) -> void:
    for keeper in keepers:
        if not is_instance_valid(keeper):
            continue
        var target_x := clampf(ball.global_position.x, -3.0, 3.0)
        var direction_x := target_x - keeper.position.x
        keeper.velocity.x = clampf(direction_x * 2.0, -4.0, 4.0)
        keeper.velocity.z = 0
        keeper.velocity.y = -1.0 if keeper.is_on_floor() else keeper.velocity.y - 20.0 * delta
        keeper.move_and_slide()

func _kick(power: float) -> void:
    if not is_instance_valid(ball) or not is_instance_valid(player):
        return

    if player.global_position.distance_to(ball.global_position) > 5.0:
        message_label.text = "MOVE CLOSER TO THE BALL"
        return

    var direction := Vector3(0, 0.15, -1)
    if move_input.length() > 0.15:
        direction = Vector3(move_input.x, 0.16, move_input.y)

    ball.apply_central_impulse(direction.normalized() * power)
    message_label.text = ""

func _check_goal() -> void:
    if not is_instance_valid(ball):
        return

    if absf(ball.global_position.x) > 3.9:
        return

    if ball.global_position.z < -HALF_Z - 1.0:
        home_score += 1
        _goal_message("GOAL! ZAYED NOVA FC")
    elif ball.global_position.z > HALF_Z + 1.0:
        away_score += 1
        _goal_message("OPPONENT GOAL")

func _goal_message(text: String) -> void:
    goal_pause = 2.0
    message_label.text = text
    _update_score()
    ball.freeze = true

func _reset_positions() -> void:
    if is_instance_valid(ball):
        ball.freeze = false
        ball.linear_velocity = Vector3.ZERO
        ball.angular_velocity = Vector3.ZERO
        ball.global_position = Vector3(0, 0.5, 5)

    if is_instance_valid(player):
        player.global_position = Vector3(0, 0, 12)
        player.velocity = Vector3.ZERO

    message_label.text = ""
