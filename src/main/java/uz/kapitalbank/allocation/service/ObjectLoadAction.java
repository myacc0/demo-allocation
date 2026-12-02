package uz.kapitalbank.allocation.service;

/**
 * What an automatic group load does with one source row or existing object.
 */
public enum ObjectLoadAction {
    CREATE, UPDATE, CLOSE, REOPEN, ERROR
}
