package com.example

class Resource {

    String name
    String type
    Boolean visible

    static constraints = {
        name nullable: false, blank: false
        type nullable: false, blank: false
        visible nullable: false
    }
}
