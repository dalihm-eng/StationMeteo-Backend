#!/usr/bin/env python3
"""
Simulateur de capteurs meteorologiques IoT pour StationMeteo-Backend.
ATTENTION : Ce script genere des donnees SIMULEES (aucun capteur physique n'est connecte).

Installation requise :
    pip install paho-mqtt

Exemples d'utilisation :
    python scripts/simulateur_meteo.py
    python scripts/simulateur_meteo.py --sensors C01,C02,C03 --interval 2
    python scripts/simulateur_meteo.py --host localhost --port 1883 --count 5
"""

import argparse
import json
import random
import signal
import sys
import time

try:
    import paho.mqtt.client as mqtt
except ImportError:
    print("[ERREUR] La bibliotheque 'paho-mqtt' est manquante.")
    print("Installez-la avec : pip install paho-mqtt")
    sys.exit(1)

running = True


def handle_signal(sig, frame):
    global running
    print("\n[SIMULATEUR] Arret demande (Ctrl+C). Fermeture propre en cours...")
    running = False


def build_mqtt_client() -> mqtt.Client:
    if hasattr(mqtt, "CallbackAPIVersion"):
        return mqtt.Client(mqtt.CallbackAPIVersion.VERSION2, client_id="station-meteo-simulateur")
    return mqtt.Client(client_id="station-meteo-simulateur")


def main():
    parser = argparse.ArgumentParser(
        description="Simulateur MQTT de capteurs meteorologiques (donnees simulees)."
    )
    parser.add_argument("--host", default="localhost", help="Hote du broker Mosquitto (defaut: localhost)")
    parser.add_argument("--port", type=int, default=1883, help="Port du broker MQTT (defaut: 1883)")
    parser.add_argument(
        "--sensors",
        default="C01,C02,C03",
        help="Liste d'identifiants capteurs separes par des virgules (defaut: C01,C02,C03)",
    )
    parser.add_argument(
        "--interval",
        type=float,
        default=3.0,
        help="Intervalle d'envoi en secondes entre chaque cycle (defaut: 3.0)",
    )
    parser.add_argument(
        "--count",
        type=int,
        default=0,
        help="Nombre de cycles a envoyer avant arret (0 = infini jusqu'a Ctrl+C)",
    )
    args = parser.parse_args()

    sensors = [s.strip() for s in args.sensors.split(",") if s.strip()]
    if not sensors:
        print("[ERREUR] Au moins un identifiant de capteur est requis.")
        sys.exit(1)

    signal.signal(signal.SIGINT, handle_signal)
    signal.signal(signal.SIGTERM, handle_signal)

    # Etat initial simule par capteur (marche aleatoire realiste)
    state = {
        sensor_id: {
            "temperature": round(random.uniform(18.0, 25.0), 1),
            "humidity": round(random.uniform(45.0, 75.0), 1),
        }
        for sensor_id in sensors
    }

    client = build_mqtt_client()
    try:
        client.connect(args.host, args.port, keepalive=60)
    except Exception as exc:
        print(f"[ERREUR] Impossible de se connecter au broker MQTT {args.host}:{args.port} -> {exc}")
        sys.exit(1)

    client.loop_start()
    print(f"[SIMULATEUR] Connecte a {args.host}:{args.port} | Capteurs simules: {', '.join(sensors)}")
    print(f"[SIMULATEUR] Intervalle: {args.interval}s | Appuyez sur Ctrl+C pour arreter.")

    cycle = 0
    try:
        while running:
            cycle += 1
            for sensor_id in sensors:
                if not running:
                    break
                # Variation douce realiste
                temp = state[sensor_id]["temperature"] + random.uniform(-0.6, 0.6)
                hum = state[sensor_id]["humidity"] + random.uniform(-2.0, 2.0)
                temp = round(max(-10.0, min(45.0, temp)), 1)
                hum = round(max(15.0, min(98.0, hum)), 1)
                state[sensor_id]["temperature"] = temp
                state[sensor_id]["humidity"] = hum

                topic = f"meteo/capteur/{sensor_id}/data"
                payload = json.dumps(
                    {
                        "sensorId": sensor_id,
                        "temperature": temp,
                        "humidity": hum,
                    }
                )
                result = client.publish(topic, payload, qos=1)
                result.wait_for_publish(timeout=5)
                print(f"[SIMULATION #{cycle}] Topic={topic} | Payload={payload}")

            if args.count > 0 and cycle >= args.count:
                break

            # Attente fractionnee pour reagir rapidement a Ctrl+C
            slept = 0.0
            while running and slept < args.interval:
                step = min(0.25, args.interval - slept)
                time.sleep(step)
                slept += step
    finally:
        client.loop_stop()
        client.disconnect()
        print("[SIMULATEUR] Deconnecte proprement.")


if __name__ == "__main__":
    main()
