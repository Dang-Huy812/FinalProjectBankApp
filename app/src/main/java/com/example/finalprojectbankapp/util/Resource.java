package com.example.finalprojectbankapp.util;
//Lớp này gói kết quả một thao tác theo 3 trạng thái: đang tải, thành công, lỗi. ViewModel sẽ dùng nó để báo cho màn hình biết cần hiện vòng quay, hiện dữ liệu, hay hiện lỗi.
public class Resource<T> {

    public enum State {
        LOADING,
        SUCCESS,
        ERROR
    }

    private final State state;
    private final T data;
    private final String message;

    private Resource(State state, T data, String message) {
        this.state = state;
        this.data = data;
        this.message = message;
    }

    public static <T> Resource<T> loading() {
        return new Resource<T>(State.LOADING, null, null);
    }

    public static <T> Resource<T> success(T data) {
        return new Resource<T>(State.SUCCESS, data, null);
    }

    public static <T> Resource<T> error(String message) {
        return new Resource<T>(State.ERROR, null, message);
    }

    public State getState() {
        return this.state;
    }

    public T getData() {
        return this.data;
    }

    public String getMessage() {
        return this.message;
    }
}