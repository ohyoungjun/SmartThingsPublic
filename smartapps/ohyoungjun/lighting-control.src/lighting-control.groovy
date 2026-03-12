/**
 *  조명제어 (Lighting Control)
 *
 *  Copyright 2019 ohyoungjun
 *
 *  Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 *  in compliance with the License. You may obtain a copy of the License at:
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software distributed under the License is distributed
 *  on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License
 *  for the specific language governing permissions and limitations under the License.
 *
 */
definition(
    name: "조명제어",
    namespace: "ohyoungjun",
    author: "ohyoungjun",
    description: "모션 센서, 시간 일정 및 재실 여부에 따라 조명을 자동으로 제어합니다.",
    category: "Convenience",
    iconUrl: "https://s3.amazonaws.com/smartapp-icons/Meta/light_motion-outlet-luminance.png",
    iconX2Url: "https://s3.amazonaws.com/smartapp-icons/Meta/light_motion-outlet-luminance@2x.png",
    iconX3Url: "https://s3.amazonaws.com/smartapp-icons/Meta/light_motion-outlet-luminance@2x.png"
)

preferences {
    section("제어할 조명 선택...") {
        input "lights", "capability.switch", title: "조명", multiple: true, required: true
    }
    section("밝기 조절 (디머 지원 시)...") {
        input "dimmers", "capability.switchLevel", title: "디머 조명", multiple: true, required: false
        input "dimLevel", "number", title: "밝기 수준 (%)", range: "1..100", required: false
    }
    section("모션 감지 시 조명 켜기...") {
        input "motionSensor", "capability.motionSensor", title: "모션 센서", required: false
        input "motionOffDelay", "number", title: "모션 멈춘 후 꺼짐 대기 시간 (분)", required: false, defaultValue: 5
    }
    section("시간 일정에 따라 제어...") {
        input "scheduleOn", "time", title: "켜짐 시간", required: false
        input "scheduleOff", "time", title: "꺼짐 시간", required: false
    }
    section("재실 여부에 따라 제어 (선택)...") {
        input "presenceSensors", "capability.presenceSensor", title: "재실 센서", multiple: true, required: false
    }
}

def installed() {
    log.debug "조명제어 설치됨: ${settings}"
    initialize()
}

def updated() {
    log.debug "조명제어 업데이트됨: ${settings}"
    unsubscribe()
    unschedule()
    initialize()
}

def initialize() {
    if (motionSensor) {
        subscribe(motionSensor, "motion", motionHandler)
    }
    if (scheduleOn) {
        schedule(scheduleOn, scheduleOnHandler)
    }
    if (scheduleOff) {
        schedule(scheduleOff, scheduleOffHandler)
    }
    if (presenceSensors) {
        subscribe(presenceSensors, "presence", presenceHandler)
    }
}

def motionHandler(evt) {
    log.debug "모션 이벤트: ${evt.value}"
    if (evt.value == "active") {
        if (isPresent()) {
            log.debug "모션 감지 - 조명 켜기"
            turnLightsOn()
        }
    } else if (evt.value == "inactive") {
        def delay = (motionOffDelay ?: 5) * 60
        runIn(delay, motionStoppedHandler, [overwrite: true])
    }
}

def motionStoppedHandler() {
    log.debug "모션 멈춤 후 대기 완료 - 조명 끄기"
    def motionState = motionSensor?.currentState("motion")
    if (motionState?.value == "inactive") {
        turnLightsOff()
    }
}

def scheduleOnHandler() {
    log.debug "일정에 따라 조명 켜기"
    if (isPresent()) {
        turnLightsOn()
    }
}

def scheduleOffHandler() {
    log.debug "일정에 따라 조명 끄기"
    turnLightsOff()
}

def presenceHandler(evt) {
    log.debug "재실 이벤트: ${evt.value}"
    if (evt.value == "not present") {
        if (!isPresent()) {
            log.debug "모든 사람 외출 - 조명 끄기"
            turnLightsOff()
        }
    }
}

private turnLightsOn() {
    lights?.on()
    if (dimmers && dimLevel) {
        dimmers?.setLevel(dimLevel)
    }
}

private turnLightsOff() {
    lights?.off()
}

private isPresent() {
    if (!presenceSensors) {
        return true
    }
    def presentCount = presenceSensors.count { it.currentPresence == "present" }
    return presentCount > 0
}
