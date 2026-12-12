extends Node3D

const FIELD_X := 105.0
const FIELD_Z := 68.0

var player: CharacterBody3D
var ball: RigidBody3D
var camera: Camera3D
var joystick := Vector2.ZERO
var sprinting := false

var home_score := 0
var away_score := 0
var score_label: Label

func _ready():
    _build_environment()
    _build_pitch()
    _build_goals()
    _build_players()
    _build_ball()
    _build_camera()
    _build_hud()

func _build_environment():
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
    light.light_energy = 1.3
    add_child(light)

func _box(parent: Node, pos: Vector3, size: Vector3, color: Color):
    var mesh := BoxMesh.new()
    mesh.size = size

    var material := StandardMaterial3D.new()
    material.albedo_color = color

    var instance := MeshInstance3D.new()
    instance.mesh = mesh
    instance.material_override = material
    instance.position = pos
    parent.add_child(instance)
    return instance

func _build_pitch():
    var ground := StaticBody3D.new()
    ground.name = "PitchGround"

    var collision := CollisionShape3D.new()
    var shape := BoxShape3D.new()
    shape.size = Vector3(FIELD_X, 0.4, FIELD_Z)
    collision.shape = shape
    collision.position.y = -0.2
    ground.add_child(collision)

    var grass := MeshInstance3D.new()
    var grass_mesh := BoxMesh.new()
    grass_mesh.size = Vector3(FIELD_X, 0.4, FIELD_Z)
    grass.mesh = grass_mesh

    var grass_mat := StandardMaterial3D.new()
    grass_mat.albedo_color = Color(0.07, 0.34, 0.13)
    grass.material_override = grass_mat
    grass.position.y = -0.2
    ground.add_child(grass)
    add_child(ground)

    var white := Color(0.92, 0.94, 0.91)
    _box(self, Vector3(0, 0.025, 0), Vector3(0.12, 0.04, FIELD_Z), white)
    _box(self, Vector3(0, 0.025, -FIELD_Z/2), Vector3(FIELD_X, 0.04, 0.12), white)
    _box(self, Vector3(0, 0.025, FIELD_Z/2), Vector3(FIELD_X, 0.04, 0.12), white)
    _box(self, Vector3(-FIELD_X/2, 0.025, 0), Vector3(0.12, 0.04, FIELD_Z), white)
    _box(self, Vector3(FIELD_X/2, 0.025, 0), Vector3(0.12, 0.04, FIELD_Z), white)

    var circle := MeshInstance3D.new()
    var circle_mesh := TorusMesh.new()
    circle_mesh.inner_radius = 9.8
    circle_mesh.outer_radius = 10.0
    circle.mesh = circle_mesh
    circle.position.y = 0.06
    circle.rotation_degrees.x = 90

    var circle_mat := StandardMaterial3D.new()
    circle_mat.albedo_color = white
    circle.material_override = circle_mat
    add_child(circle)

func _build_goals():
    var white := Color(0.95, 0.95, 0.95)

    for z in [-FIELD_Z/2 - 2.0, FIELD_Z/2 + 2.0]:
        _box(self, Vector3(-3.7, 1.2, z), Vector3(0.18, 2.4, 0.18), white)
        _box(self, Vector3(3.7, 1.2, z), Vector3(0.18, 2.4, 0.18), white)
        _box(self, Vector3(0, 2.4, z), Vector3(7.4, 0.18, 0.18), white)

func _make_player(pos: Vector3, color: Color, controlled := false) -> CharacterBody3D:
    var body := CharacterBody3D.new()
    body.position = pos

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

    var mat := StandardMaterial3D.new()
    mat.albedo_color = color
    model.material_override = mat
    model.position.y = 0.95
    body.add_child(model)

    add_child(body)

    if controlled:
        player = body

    return body

func _build_players():
    _make_player(Vector3(0, 0, 12), Color(0.35, 0.12, 0.85), true)

    var home := [
        Vector3(-15,0,10), Vector3(15,0,10),
        Vector3(-30,0,0), Vector3(-10,0,0),
        Vector3(10,0,0), Vector3(30,0,0),
        Vector3(-15,0,-15), Vector3(15,0,-15),
        Vector3(0,0,-25), Vector3(-35,0,25),
        Vector3(35,0,25)
    ]

    var away := [
        Vector3(-15,0,-10), Vector3(15,0,-10),
        Vector3(-30,0,0), Vector3(-10,0,0),
        Vector3(10,0,0), Vector3(30,0,0),
        Vector3(-15,0,15), Vector3(15,0,15),
        Vector3(0,0,25), Vector3(-35,0,-25),
        Vector3(35,0,-25)
    ]

    for p in home:
        _make_player(p, Color(0.3, 0.12, 0.8))

    for p in away:
        _make_player(p, Color(0.85, 0.12, 0.12))

func _build_ball():
    ball = RigidBody3D.new()
    ball.position = Vector3(0, 0.5, 5)
    ball.mass = 0.45
    ball.linear_damp = 0.5
    ball.angular_damp = 0.5

    var shape := SphereShape3D.new()
    shape.radius = 0.38

    var collision := CollisionShape3D.new()
    collision.shape = shape
    ball.add_child(collision)

    var visual := MeshInstance3D.new()
    var mesh := SphereMesh.new()
    mesh.radius = 0.38
    mesh.height = 0.76
    visual.mesh = mesh

    var mat := StandardMaterial3D.new()
    mat.albedo_color = Color.WHITE
    visual.material_override = mat
    ball.add_child(visual)

    add_child(ball)

func _build_camera():
    camera = Camera3D.new()
    camera.current = true
    camera.fov = 65
    add_child(camera)
    _update_camera()

func _update_camera():
    if player == null:
        return

    camera.global_position = player.global_position + Vector3(0, 20, 26)
    camera.look_at(player.global_position + Vector3(0, 0, -5), Vector3.UP)

func _build_hud():
    var hud := CanvasLayer.new()
    add_child(hud)

    score_label = Label.new()
    score_label.text = "ZAYED NOVA     0 - 0     OPPONENT"
    score_label.position = Vector2(20, 18)
    score_label.add_theme_font_size_override("font_size", 24)
    score_label.add_theme_color_override("font_color", Color.WHITE)
    hud.add_child(score_label)

    var controls = load("res://scripts/touch_controls.gd").new()
    controls.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)
    controls.move_changed.connect(_on_move_changed)
    controls.action_pressed.connect(_on_action_pressed)
    hud.add_child(controls)

func _on_move_changed(value: Vector2):
    joystick = value

func _on_action_pressed(action: String):
    if action == "shoot":
        _kick(28.0)
    elif action == "pass":
        _kick(13.0)
    elif action == "sprint":
        sprinting = not sprinting

func _physics_process(delta):
    if player == null:
        return

    var direction := Vector3(joystick.x, 0, joystick.y)

    if Input.is_key_pressed(KEY_LEFT):
        direction.x -= 1
    if Input.is_key_pressed(KEY_RIGHT):
        direction.x += 1
    if Input.is_key_pressed(KEY_UP):
        direction.z -= 1
    if Input.is_key_pressed(KEY_DOWN):
        direction.z += 1

    direction = direction.normalized()

    var speed := 8.0
    if sprinting or Input.is_key_pressed(KEY_SHIFT):
        speed = 12.0

    player.velocity.x = direction.x * speed
    player.velocity.z = direction.z * speed

    if not player.is_on_floor():
        player.velocity.y -= 24.0 * delta
    else:
        player.velocity.y = 0

    player.move_and_slide()
    _update_camera()
    _check_goal()

func _kick(power: float):
    if ball == null or player == null:
        return

    var distance := player.global_position.distance_to(ball.global_position)
    if distance > 4.5:
        return

    var direction := Vector3(0, 0.12, -1)

    if joystick.length() > 0.15:
        direction = Vector3(joystick.x, 0.12, joystick.y)

    ball.apply_central_impulse(direction.normalized() * power)

func _check_goal():
    if abs(ball.global_position.x) > 4.2:
        return

    if ball.global_position.z < -FIELD_Z/2 - 1:
        home_score += 1
        _reset_ball()
    elif ball.global_position.z > FIELD_Z/2 + 1:
        away_score += 1
        _reset_ball()

    score_label.text = "ZAYED NOVA     %d - %d     OPPONENT" % [home_score, away_score]

func _reset_ball():
    ball.linear_velocity = Vector3.ZERO
    ball.angular_velocity = Vector3.ZERO
    ball.global_position = Vector3(0, 0.5, 5)
